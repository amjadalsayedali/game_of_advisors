package de.propra.game_of_advisors.user.infrastructure;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Set;

@Table("users")
public record UserRow(
        @Id
        @Column("github_user_id")
        Long githubUserId,

        @MappedCollection(idColumn = "user_id")
        Set<UserRoleRow> roles
) {
}
