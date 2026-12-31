package com.melodia.admin;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.melodia.admin.dto.UserFilter;
import com.melodia.admin.dto.UserRole;
import com.melodia.admin.dto.UserView;

/** What user management needs from the account module, which owns the users. */
public interface UserDirectory {

    /** Search looks in the email and the display name, ignoring upper and lower case. */
    Page<UserView> find(UserFilter filter, Pageable pageable);

    Optional<UserView> findById(long id);

    void changeRole(long id, UserRole role);

    void setEnabled(long id, boolean enabled);

    void delete(long id);
}
