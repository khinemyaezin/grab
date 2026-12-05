package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.ContextSelectionService;
import com.grab.service.authorizationserver.core.user.IamAccessContext;
import com.grab.service.authorizationserver.core.user.IamUser;
import com.grab.service.authorizationserver.core.user.IamUserRepository;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;

@Controller
public class ContextSelectionController {
    private final ContextSelectionService contextService;
    private final IamUserRepository users;
    private final SelectedContextSessionStore sessionStore;
    private final RequestCache requestCache;

    public ContextSelectionController(ContextSelectionService contextService,
                                      IamUserRepository users,
                                      SelectedContextSessionStore sessionStore,
                                      RequestCache requestCache) {
        this.contextService = contextService;
        this.users = users;
        this.sessionStore = sessionStore;
        this.requestCache = requestCache;
    }

    @GetMapping("/oauth2/select-context")
    public String showSelectContext(Authentication auth,
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    Model model) {
        if (auth == null || !auth.isAuthenticated()) {
            return "redirect:/login";
        }
        String iamUserId = auth.getName();
        Optional<IamUser> userOptional = users.findById(iamUserId);
        IamUser user = userOptional.orElseThrow();
        List<IamAccessContext> contexts = contextService.getOrSyncContexts(iamUserId);

        Optional<SelectedContext> automatic = contextService.resolveSingleOrOnboarding(user, contexts);
        if (automatic.isPresent()) {
            SelectedContext selected = automatic.get();
            sessionStore.saveAndMarkJustSelected(request, selected);
            return redirectToSaved(request, response);
        }

        model.addAttribute("contexts", contexts);
        model.addAttribute("user", user);
        return "select-context";
    }

    @PostMapping("/oauth2/select-context")
    public String handleSelectContext(@RequestParam("assignmentId") String assignmentId,
                                      Authentication auth,
                                      HttpServletRequest request,
                                      HttpServletResponse response) {
        if (auth == null || !auth.isAuthenticated()) {
            return "redirect:/login";
        }
        String iamUserId = auth.getName();
        SelectedContext selected = contextService.resolveSelection(iamUserId, assignmentId);
        sessionStore.saveAndMarkJustSelected(request, selected);
        return redirectToSaved(request, response);
    }

    private String redirectToSaved(HttpServletRequest request, HttpServletResponse response) {
        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null) {
            String redirectUrl = savedRequest.getRedirectUrl();
            requestCache.removeRequest(request, response);
            return "redirect:" + redirectUrl;
        }
        return "redirect:/";
    }
}
