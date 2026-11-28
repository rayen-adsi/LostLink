package com.lostlink.common.rmi;

import com.lostlink.common.dto.CategoryDTO;
import com.lostlink.common.dto.LocationDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.dto.ReportRequest;
import com.lostlink.common.dto.ReportSearchCriteria;
import com.lostlink.common.exception.LostLinkException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface ReportService extends Remote {

    List<CategoryDTO> getCategories() throws RemoteException;

    List<LocationDTO> getLocations() throws RemoteException;

    ReportDTO createReport(String token, ReportRequest request)
            throws RemoteException, LostLinkException;

    ReportDTO updateReport(String token, long reportId, ReportRequest request)
            throws RemoteException, LostLinkException;

    void deleteReport(String token, long reportId) throws RemoteException, LostLinkException;

    ReportDTO getReport(String token, long reportId) throws RemoteException, LostLinkException;

    byte[] getReportImage(String token, long reportId) throws RemoteException, LostLinkException;

    List<ReportDTO> searchReports(String token, ReportSearchCriteria criteria)
            throws RemoteException, LostLinkException;

    List<ReportDTO> getMyReports(String token) throws RemoteException, LostLinkException;

    void markAsReturned(String token, long reportId) throws RemoteException, LostLinkException;
}