package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record RoleDefinition(
        String id,
        String name,
        String description,
        List<RoleResourceDefinition> resources,
        List<String> starterSkills,
        List<RoleSkillVariant> skillVariants,
        List<SkillTreeNode> skillTreeNodes
) {
    public static final Codec<RoleDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(RoleDefinition::id),
            Codec.STRING.fieldOf("name").forGetter(RoleDefinition::name),
            Codec.STRING.optionalFieldOf("description", "").forGetter(RoleDefinition::description),
            Codec.list(RoleResourceDefinition.CODEC).optionalFieldOf("resources", List.of()).forGetter(RoleDefinition::resources),
            Codec.list(Codec.STRING).optionalFieldOf("starter_skills", List.of()).forGetter(RoleDefinition::starterSkills),
            Codec.list(RoleSkillVariant.CODEC).optionalFieldOf("skill_variants", List.of()).forGetter(RoleDefinition::skillVariants),
            Codec.list(SkillTreeNode.CODEC).optionalFieldOf("skill_tree_nodes", List.of()).forGetter(RoleDefinition::skillTreeNodes)
    ).apply(instance, RoleDefinition::new));

    public RoleDefinition {
        resources = List.copyOf(resources);
        starterSkills = List.copyOf(starterSkills);
        skillVariants = List.copyOf(skillVariants);
        skillTreeNodes = List.copyOf(skillTreeNodes);
    }
}
