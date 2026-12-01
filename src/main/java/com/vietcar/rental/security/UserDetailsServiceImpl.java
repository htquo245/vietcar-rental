package com.vietcar.rental.security;

import com.vietcar.rental.entity.User;
import com.vietcar.rental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String loginInput) throws UsernameNotFoundException {
        User user = userRepository.findByUsernameOrEmailWithRoles(loginInput)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + loginInput));
        return new CustomUserDetails(user);
    }
}