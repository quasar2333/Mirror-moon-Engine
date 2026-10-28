"""Recover the original palette and its verified loop geometry without executing Lua."""
from pathlib import Path
from analyze_jx3_lua51 import Reader
from read_jx3_headtop import literal_tables


def profile(source):
    source = Path(source)
    color = source/'UI/Config/Default/ColorTablePanel.lua'
    reader = Reader(color.read_bytes())
    reader.function()
    main, constants = reader.bytecode[0]
    # InitColorTable captures R0 from the main constructor: maximum column index 7.
    if main[0] & 63 != 1 or main[0] >> 6 & 255 != 0 or constants[main[0] >> 14] != 7:
        raise ValueError('Unknown original color-table column declaration')
    children = [i for i, f in enumerate(reader.prototypes) if f['depth'] == 1]
    captures = [i for i, w in enumerate(main[:-1]) if w & 63 == 36 and children[w >> 14] == 2]
    if len(captures) != 1 or main[captures[0]+1] & 63 != 0 or main[captures[0]+1] >> 23 & 511 != 0:
        raise ValueError('Original color-table column capture differs')
    code, _ = reader.bytecode[2]
    sequence = [(w & 63, w >> 6 & 255, w >> 23 & 511, w >> 14 & 511) for w in code[44:50]]
    if sequence != [(12,11,11,277),(4,19,0,0),(24,0,19,11),(22,0,256,1),(1,11,0,10),(12,8,8,10)]:
        raise ValueError('Unknown original color-table row-wrap rule')
    # The counter starts at zero and wraps only after incrementing past 7: eight columns.
    palette = literal_tables(color, ['tColor'])['tColor']
    values = []
    for index in range(1, len(palette)+1):
        rgb = [int(palette[index][key]) for key in ['r','g','b']]
        if any(value < 0 or value > 255 for value in rgb):
            raise ValueError('Original palette channel outside byte range')
        values.append(rgb[0] << 16 | rgb[1] << 8 | rgb[2])
    ramp = Reader((source/'UI/Config/Default/UISetting_HeadTop.lua').read_bytes())
    ramp.function()
    code, constants = ramp.bytecode[18]
    if constants != [0,42,1,'table','insert','r',6,'g','b'] or [w & 63 for w in code] != [10,1,1,1,32,5,6,0,10,14,9,14,9,14,9,28,31,30,30]:
        raise ValueError('Unknown original caption grayscale constructor')
    if [(w >> 23 & 511,w >> 14 & 511) for w in [code[9],code[11],code[13]]] != [(4,262)]*3:
        raise ValueError('Original caption grayscale multiplier differs')
    gray = [index * int(constants[6]) * 0x010101 for index in range(int(constants[0]),int(constants[1])+1,int(constants[2]))]
    return dict(columns=8, defaultPalette=values, headTopPalette=gray)
