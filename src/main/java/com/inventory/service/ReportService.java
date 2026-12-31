package com.inventory.service;

import com.inventory.dao.ReportDAO;
import com.inventory.model.ReportSummary;

import java.sql.Date;
import java.sql.SQLException;

public class ReportService {

    private final ReportDAO reportDAO;

    public ReportService() {
        this.reportDAO = new ReportDAO();
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    public ReportSummary getReportSummary() throws SQLException {
        return reportDAO.getReportSummary();
    }

    public ReportSummary getReportSummary(Integer warehouseId, Date fromDate, Date toDate) throws SQLException {
        return reportDAO.getReportSummary(warehouseId, fromDate, toDate);
    }
}
