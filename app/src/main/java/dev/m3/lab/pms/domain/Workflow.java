package dev.m3.lab.pms.domain;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * One work type's workflow, loaded from data. It alone decides whether a move is allowed:
 * a hidden button is a convenience, this check is the rule.
 */
public record Workflow(String type, String name, List<Step> steps, List<Transition> transitions) {

    public Step step(String code) {
        return steps.stream().filter(s -> s.code().equals(code)).findFirst()
                .orElseThrow(() -> new NoSuchElementException(type + " step " + code));
    }

    public int progressOf(WorkItem item) {
        return step(item.step()).progress();
    }

    /** Every transition that leaves the item's current step, allowed or not. */
    public List<Transition> from(WorkItem item) {
        return transitions.stream().filter(t -> t.from().equals(item.step())).toList();
    }

    /** Empty when allowed; otherwise the reason, in words a user understands. */
    public Optional<String> denial(WorkItem item, Member member, Transition t) {
        if (!t.from().equals(item.step())) {
            return Optional.of("현재 단계(" + step(item.step()).name() + ")에서는 할 수 없는 처리입니다");
        }
        if (member.role() != t.role()) {
            return Optional.of(t.role().label() + "만 할 수 있습니다");
        }
        if (t.ownerOnly() && !member.id().equals(item.assigneeId())) {
            return Optional.of("본인이 담당한 업무만 진행할 수 있습니다");
        }
        if (item.rejected() && t.kind() != TransitionKind.RESUBMIT) {
            return Optional.of("반려 상태입니다. 담당자가 재제출해야 진행됩니다");
        }
        if (!item.rejected() && t.kind() == TransitionKind.RESUBMIT) {
            return Optional.of("반려된 업무만 재제출할 수 있습니다");
        }
        return Optional.empty();
    }

    public WorkItem apply(WorkItem item, Member member, String transitionId) {
        Transition t = transitions.stream().filter(x -> x.id().equals(transitionId)).findFirst()
                .orElseThrow(() -> new TransitionDenied("이 업무 유형에 없는 처리입니다"));
        denial(item, member, t).ifPresent(reason -> { throw new TransitionDenied(reason); });
        return switch (t.kind()) {
            case FORWARD -> item.moved(t.to(), false);
            case REJECT -> t.stays() ? item.moved(item.step(), true) : item.moved(t.to(), false);
            case RESUBMIT -> item.moved(item.step(), false);
        };
    }
}
