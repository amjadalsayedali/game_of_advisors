package de.propra.game_of_advisors.advisor.infrastructure;

import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("advisor_fields")
public record AdvisorFieldRow(
        @Column("field_name") String name
) {
}