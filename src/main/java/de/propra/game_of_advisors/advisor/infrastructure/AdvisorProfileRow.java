package de.propra.game_of_advisors.advisor.infrastructure;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Set;

@Table("advisor_profiles")
public record AdvisorProfileRow(

        @Id
        @Column("owner_id")
        Long ownerId,

        @Column("name")
        String name,

        @Column("contact_information")
        String contactInformation,

        @MappedCollection(idColumn = "advisor_id")
        Set<AdvisorFieldRow> fields,

        @Version
        @Column("version")
        long version

) {
}