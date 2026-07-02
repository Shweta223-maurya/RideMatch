package com.ridematching.auth.service;

public interface TokenService {

    String generateToken(AppUserDetails userDetails);
}
