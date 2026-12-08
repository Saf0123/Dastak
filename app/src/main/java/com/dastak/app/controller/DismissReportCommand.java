package com.dastak.app.controller;

import com.dastak.app.model.Report;
import com.dastak.app.model.ReportStatus;

/** CONCRETE COMMAND - marks a report DISMISSED without hiding content or suspending anyone. */
public class DismissReportCommand implements ModerationCommand {
    private final ModerationController controller;
    private final Report report;
    private final String adminNote;
    private final Callback<Void> callback;

    public DismissReportCommand(ModerationController controller, Report report,
                                String adminNote, Callback<Void> callback) {
        this.controller = controller;
        this.report = report;
        this.adminNote = adminNote;
        this.callback = callback;
    }

    @Override
    public void execute() {
        controller.executeReportAction(report, ReportStatus.DISMISSED, adminNote, false, false, callback);
    }
}
