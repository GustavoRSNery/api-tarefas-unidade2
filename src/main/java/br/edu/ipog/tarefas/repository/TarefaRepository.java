package br.edu.ipog.tarefas.repository;

import br.edu.ipog.tarefas.model.Prioridade;
import br.edu.ipog.tarefas.model.StatusTarefa;
import br.edu.ipog.tarefas.model.Tarefa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TarefaRepository extends JpaRepository<Tarefa, Long> {

	@Query("""
			select t from Tarefa t
			where (:status is null or t.status = :status)
			  and (:prioridade is null or t.prioridade = :prioridade)
			order by t.id
			""")
	List<Tarefa> filtrar(@Param("status") StatusTarefa status, @Param("prioridade") Prioridade prioridade);

	boolean existsByTituloIgnoreCase(String titulo);

	boolean existsByTituloIgnoreCaseAndIdNot(String titulo, Long id);
}
