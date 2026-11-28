package com.tssc.backend.security;

import com.tssc.backend.entity.AppUser;
import com.tssc.backend.repository.AppUserRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.Locale;

@Service
public class AppUserDetailsService implements UserDetailsService {
 private final AppUserRepository users;
 public AppUserDetailsService(AppUserRepository users){this.users=users;}
 @Override public UserDetails loadUserByUsername(String userId){
  AppUser user=users.findById(userId).orElseThrow(()->new UsernameNotFoundException("User not found"));
  return User.withUsername(user.getId()).password(user.getPasswordHash()).authorities("ROLE_"+user.getRole().toUpperCase(Locale.ROOT)).disabled(!user.isEnabled()).build();
 }
}
