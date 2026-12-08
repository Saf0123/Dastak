package com.dastak.app.controller;

import com.dastak.app.model.Report;
import com.dastak.app.model.ReportStatus;

/** CONCRETE COMMAND - hides reported content and marks the report RESOLVED in one batch. */
public class ResolveReportCommand implements ModerationCommand {
    private final ModerationController controller;
    private final Report report;
    private final String adminNote;
    private final Callback<Void> callback;

    public ResolveReportCommand(ModerationController controller, Report report,
                                String adminNote, Callback<Void> callback) {
        this.controller = controller;
        this.report = report;
        this.adminNote = adminNote;
        this.callback = callback;
    }

    @Override
    public void execute() {
        controller.executeReportAction(report, ReportStatus.RESOLVED, adminNote, true, false, callback);
    }
}
