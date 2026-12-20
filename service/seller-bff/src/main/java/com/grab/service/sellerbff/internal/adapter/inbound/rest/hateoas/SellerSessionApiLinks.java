package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerSessionAccessInvitationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerSessionController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerSessionApiLinks {

    private SellerSessionApiLinks() {
    }

    public static Link getSession() {
        return linkTo(methodOn(SellerSessionController.class).getSession(null))
                .withRel("get-session");
    }

    public static Link listAccessAssignments() {
        return linkTo(methodOn(SellerSessionController.class).listAccessAssignments(null))
                .withRel("list-access-assignments");
    }

    public static Link switchContext() {
        return linkTo(methodOn(SellerSessionController.class).switchContext(null))
                .withRel("switch-context");
    }

    public static Link selectContext(String assignmentId) {
        return linkTo(methodOn(SellerSessionController.class).selectContext(assignmentId, null))
                .withRel("select-context");
    }

    public static Link listAccessInvitations() {
        return linkTo(methodOn(SellerSessionAccessInvitationController.class).listAccessInvitations())
                .withRel("list-access-invitations");
    }

    public static Link acceptAccessInvitationByToken() {
        return linkTo(methodOn(SellerSessionAccessInvitationController.class).acceptAccessInvitationByToken(null))
                .withRel("accept-access-invitation-by-token");
    }

    public static Link acceptAccessInvitation(String invitationId) {
        return linkTo(methodOn(SellerSessionAccessInvitationController.class).acceptAccessInvitation(invitationId))
                .withRel("accept-access-invitation");
    }
}
