package com.ironfuel.store.repo;

import com.ironfuel.store.model.AdminCredential;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminCredentialRepository extends JpaRepository<AdminCredential, String> {
}