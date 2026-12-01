package org.example.grupo_4_gameeducator.aluno.internal.persistence;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlunoRepository extends JpaRepository<AlunoEntity, Long> {

    /** Ranking: UMA consulta so com as colunas necessarias (o findAll carregaria as 3 colecoes de cada aluno). */
    @Query("select a.id as id, a.nome as nome, a.totalCursos as totalCursos, a.saldoMoedas as saldoMoedas "
            + "from AlunoEntity a")
    List<ResumoProjection> listarResumos();

    /** Projecao do Spring Data: o proxy le as colunas pelos apelidos da consulta. */
    interface ResumoProjection {
        Long getId();
        String getNome();
        int getTotalCursos();
        int getSaldoMoedas();
    }
}
