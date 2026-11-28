package com.lostlink.common.rmi;

import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.exception.LostLinkException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface MatchService extends Remote {

    List<MatchDTO> getMyMatches(String token) throws RemoteException, LostLinkException;

    MatchDTO getMatch(String token, long matchId) throws RemoteException, LostLinkException;
}