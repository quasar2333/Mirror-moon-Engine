package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record SkillTreeNode(
        String id,
        String skillId,
        int x,
        int y,
        List<String> prerequisiteNodeIds
) {
    public static final Codec<SkillTreeNode> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(SkillTreeNode::id),
            Codec.STRING.fieldOf("skill_id").forGetter(SkillTreeNode::skillId),
            Codec.INT.fieldOf("x").forGetter(SkillTreeNode::x),
            Codec.INT.fieldOf("y").forGetter(SkillTreeNode::y),
            Codec.list(Codec.STRING).optionalFieldOf("prerequisite_node_ids", List.of()).forGetter(SkillTreeNode::prerequisiteNodeIds)
    ).apply(instance, SkillTreeNode::new));

    public SkillTreeNode {
        prerequisiteNodeIds = List.copyOf(prerequisiteNodeIds);
    }
}
