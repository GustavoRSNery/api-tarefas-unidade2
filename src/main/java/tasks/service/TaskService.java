package tasks.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tasks.dto.TaskRequest;
import tasks.dto.TaskResponse;
import tasks.exception.DuplicateTitleException;
import tasks.exception.TaskNotFoundException;
import tasks.model.Priority;
import tasks.model.Task;
import tasks.model.TaskStatus;
import tasks.repository.TaskRepository;

import java.util.List;

/** Business rules. The controller only translates HTTP; every rule lives here. */
@Service
public class TaskService {

	private final TaskRepository repository;

	public TaskService(TaskRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public List<TaskResponse> list(TaskStatus status, Priority priority) {
		return repository.filter(status, priority).stream().map(TaskResponse::from).toList();
	}

	@Transactional(readOnly = true)
	public TaskResponse get(Long id) {
		return TaskResponse.from(find(id));
	}

	@Transactional
	public TaskResponse create(TaskRequest req) {
		String title = req.title().strip();
		if (repository.existsByTitleIgnoreCase(title)) {
			throw new DuplicateTitleException(title);
		}
		Task task = new Task();
		apply(task, req, title);
		task.setStatus(req.status() != null ? req.status() : TaskStatus.PENDING);
		task.setPriority(req.priority() != null ? req.priority() : Priority.MEDIUM);
		return TaskResponse.from(repository.save(task));
	}

	@Transactional
	public TaskResponse update(Long id, TaskRequest req) {
		Task task = find(id);
		String title = req.title().strip();
		if (repository.existsByTitleIgnoreCaseAndIdNot(title, id)) {
			throw new DuplicateTitleException(title);
		}
		apply(task, req, title);
		task.setStatus(req.status());
		task.setPriority(req.priority());
		return TaskResponse.from(repository.saveAndFlush(task));
	}

	@Transactional
	public void delete(Long id) {
		repository.delete(find(id));
	}

	private Task find(Long id) {
		return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
	}

	private static void apply(Task task, TaskRequest req, String title) {
		task.setTitle(title);
		String description = req.description() == null ? null : req.description().strip();
		task.setDescription(description == null || description.isEmpty() ? null : description);
		task.setDueDate(req.dueDate());
	}
}
