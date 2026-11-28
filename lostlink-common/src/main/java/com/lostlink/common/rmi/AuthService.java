package com.lostlink.common.rmi;

import com.lostlink.common.dto.LoginResult;
import com.lostlink.common.dto.UserDTO;
import com.lostlink.common.enums.UserType;
import com.lostlink.common.exception.LostLinkException;
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface AuthService extends Remote {

    UserDTO register(String fullName, String email, String password,
                     UserType userType, String phone) throws RemoteException, LostLinkException;

    LoginResult login(String email, String password) throws RemoteException, LostLinkException;

    void logout(String token) throws RemoteException;

    UserDTO getProfile(String token) throws RemoteException, LostLinkException;

    UserDTO updateProfile(String token, String fullName, String phone)
            throws RemoteException, LostLinkException;
}