package de.propra.game_of_advisors.user.infrastructure;

import de.propra.game_of_advisors.user.domain.UserRole;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("user_roles")
public record UserRoleRow(
        @Column("role") UserRole role
        ) {
}
