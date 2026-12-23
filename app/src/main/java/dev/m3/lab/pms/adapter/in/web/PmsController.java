package dev.m3.lab.pms.adapter.in.web;

import dev.m3.lab.pms.application.port.in.MoveWorkItemUseCase;
import dev.m3.lab.pms.application.port.in.MoveWorkItemUseCase.Moved;
import dev.m3.lab.pms.application.port.in.ViewProjectUseCase;
import dev.m3.lab.pms.domain.TransitionDenied;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

/**
 * The page sends every button, allowed or not, to the same endpoint: the domain decides.
 * A refused move comes back as a message instead of being hidden, so the rule is visible.
 */
@Controller
public class PmsController {

    private final ViewProjectUseCase view;
    private final MoveWorkItemUseCase move;

    public PmsController(ViewProjectUseCase view, MoveWorkItemUseCase move) {
        this.view = view;
        this.move = move;
    }

    @GetMapping("/pms")
    public String page(@RequestParam(defaultValue = "kim") String as, Model model) {
        model.addAttribute("d", view.view(as));
        return "pms";
    }

    @PostMapping("/pms/items/{itemId}/moves")
    public String move(@PathVariable long itemId, @RequestParam String transition, @RequestParam String as,
                       RedirectAttributes flash) {
        try {
            Moved m = move.move(itemId, as, transition);
            flash.addFlashAttribute("ok", String.format(Locale.ROOT,
                    "%s · %s: %s → %s  |  %s %.1f%% → %.1f%%  |  프로젝트 %.1f%% → %.1f%%",
                    m.itemTitle(), m.label(), m.fromStep(), m.toStep(), m.taskName(), m.taskBefore(), m.taskAfter(),
                    m.projectBefore(), m.projectAfter()));
        } catch (TransitionDenied e) {
            flash.addFlashAttribute("denied", e.getMessage());
        }
        flash.addFlashAttribute("focus", itemId);
        return "redirect:/pms?as=" + as + "#item-" + itemId;
    }
}
