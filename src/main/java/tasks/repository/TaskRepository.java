package tasks.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tasks.model.Priority;
import tasks.model.Task;
import tasks.model.TaskStatus;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

	@Query("""
			select t from Task t
			where (:status is null or t.status = :status)
			  and (:priority is null or t.priority = :priority)
			order by t.id
			""")
	List<Task> filter(@Param("status") TaskStatus status, @Param("priority") Priority priority);

	boolean existsByTitleIgnoreCase(String title);

	boolean existsByTitleIgnoreCaseAndIdNot(String title, Long id);
}
