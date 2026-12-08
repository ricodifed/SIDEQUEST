package it.unina.sidequest.user.repository;

import it.unina.sidequest.user.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByNicknameIgnoreCase(String nickname);

    Page<User> findByEmailContainingIgnoreCaseOrNicknameContainingIgnoreCase(String email, String nickname,
                                                                            Pageable pageable);
}
