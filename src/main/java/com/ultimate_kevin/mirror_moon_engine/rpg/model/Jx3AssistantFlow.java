package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;
import java.util.function.Predicate;

/** The original custom cursor walks the queue; the default list restarts at highest priority. */
public final class Jx3AssistantFlow {
    private final List<String> queue;
    private final boolean customized;
    private int cursor;

    public Jx3AssistantFlow(List<String> queue,boolean customized){
        this.queue=List.copyOf(queue);this.customized=customized;
    }

    public Optional<String> next(Predicate<String> available){
        for(int checked=0;checked<queue.size();checked++){
            int index=customized?(cursor+checked)%queue.size():checked;
            String id=queue.get(index);
            if(available.test(id)){
                if(customized)cursor=(index+1)%queue.size();
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    public static List<String> defaults(Collection<SkillDefinition> equipped){
        return equipped.stream().filter(s->!s.kungfu.heart()&&s.ui.autoPriority!=null)
                .sorted(Comparator.comparingInt((SkillDefinition s)->s.ui.autoPriority).reversed())
                .map(s->s.id).distinct().toList();
    }
}
