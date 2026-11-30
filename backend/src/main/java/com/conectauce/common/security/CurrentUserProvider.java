package com.conectauce.common.security;

import com.conectauce.usuario.model.AppUser;

public interface CurrentUserProvider {

    AppUser requireCurrentUser();
}
