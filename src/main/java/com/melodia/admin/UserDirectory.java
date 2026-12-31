package com.melodia.admin;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.melodia.admin.dto.UserFilter;
import com.melodia.admin.dto.UserRole;
import com.melodia.admin.dto.UserView;

/** What user management needs from the account module, which owns the users. */
public interface UserDirectory {

    /** Search looks in the email and the display name, ignoring upper and lower case. */
    Page<UserView> find(UserFilter filter, Pageable pageable);

    /**
     * Gives every matching user to the action, one at a time, oldest first. For exports: it must read the rows from the
     * database in small groups and never load them all.
     */
    void forEach(UserFilter filter, Consumer<UserView> action);

    long count();

    long countCreatedSince(Instant start);

    Optional<UserView> findById(long id);

    void changeRole(long id, UserRole role);

    void setEnabled(long id, boolean enabled);

    void delete(long id);
}
