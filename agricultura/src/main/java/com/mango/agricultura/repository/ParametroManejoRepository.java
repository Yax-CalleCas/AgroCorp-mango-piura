package com.mango.agricultura.repository;

import com.mango.agricultura.model.ParametroManejo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ParametroManejoRepository extends JpaRepository<ParametroManejo, Integer> {

    List<ParametroManejo> findByActivoTrueOrderByClaveAsc();
}
