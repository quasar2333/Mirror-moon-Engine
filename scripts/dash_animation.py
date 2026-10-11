"""Editable six-bone straight-dash clip, shared by both shipped player rigs."""

def dash_clip():
    parts = ['head', 'body', 'right_arm', 'left_arm', 'right_leg', 'left_leg']
    # Positive Bedrock body pitch becomes a forward lean on the vanilla skeleton.
    frames = [
        (0, [[0,0,0]]*6),
        (.06, [[-4,0,0],[14,0,0],[22,0,8],[10,0,-8],[28,0,0],[-22,0,0]]),
        (.12, [[-8,0,0],[30,0,0],[-55,0,12],[-48,0,-12],[-38,0,0],[52,0,0]]),
        (.28, [[-8,0,0],[32,0,0],[-62,0,10],[-55,0,-10],[-18,0,0],[28,0,0]]),
        (.45, [[-6,0,0],[26,0,0],[-48,0,10],[-42,0,-10],[28,0,0],[-30,0,0]]),
        (.61, [[-5,0,0],[22,0,0],[-38,0,8],[-32,0,-8],[-24,0,0],[32,0,0]]),
        (.72, [[-2,0,0],[12,0,0],[12,0,8],[18,0,-8],[15,0,0],[-12,0,0]]),
        (.8, [[0,0,0]]*6),
    ]
    return dict(animation_length=.8, loop=False, bones={
        part: dict(rotation={str(time): dict(post=pose[index], lerp_mode='catmullrom')
                             for time, pose in frames})
        for index, part in enumerate(parts)
    })
