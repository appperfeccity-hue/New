package com.perfeccity.wallcraft.tps.internal.storage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TpsDocumentRepository extends JpaRepository<TpsDocument, String> {

    @Query(value = "SELECT nextval('tps.document_seq')", nativeQuery = true)
    long nextDocumentNumber();
}
