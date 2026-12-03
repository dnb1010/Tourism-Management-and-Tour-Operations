package TourSystem.Business.ReportsAndStatistics;

import TourSystem.Domain.ReportsAndStatistics.Report;
import TourSystem.Domain.ReportsAndStatistics.ReportCriteria;

public interface IReportGenerator {
    Report generate(ReportCriteria criteria);
}
