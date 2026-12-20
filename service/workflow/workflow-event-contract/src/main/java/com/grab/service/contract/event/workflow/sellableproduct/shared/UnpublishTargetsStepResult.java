package com.grab.service.contract.event.workflow.sellableproduct.shared;

import java.util.List;

public record UnpublishTargetsStepResult(
        List<PublishedTarget> unpublishedTargets
) {}
