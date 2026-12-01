package tasks.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tasks.repository.TaskRepository;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Endpoint integration tests: every operation has success and failure cases. */
@SpringBootTest
@AutoConfigureMockMvc
class TaskControllerTest {

	private static final String URL = "/api/tarefas";
	private static final String TOMORROW = LocalDate.now().plusDays(1).toString();

	@Autowired
	MockMvc mvc;

	@Autowired
	TaskRepository repository;

	@BeforeEach
	void clean() {
		repository.deleteAll();
	}

	private long create(String title) throws Exception {
		MvcResult r = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"" + title + "\"}"))
				.andExpect(status().isCreated()).andReturn();
		String location = r.getResponse().getHeader("Location");
		return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
	}

	// ---------- POST ----------

	@Test
	void post_createsWithDefaults_201WithLocation() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
						{"title":"  Estudar Spring  ","description":"Unidade 2","dueDate":"%s"}
						""".formatted(TOMORROW)))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", startsWith("http://localhost/api/tarefas/")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Estudar Spring"))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.priority").value("MEDIUM"))
				.andExpect(jsonPath("$.overdue").value(false))
				.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	void post_invalidFields_400WithFieldList() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
						{"title":"ab","dueDate":"2000-01-01"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.path").value(URL))
				.andExpect(jsonPath("$.fields", hasSize(2)))
				.andExpect(jsonPath("$.fields[0].field").value("dueDate"))
				.andExpect(jsonPath("$.fields[1].field").value("title"));
	}

	@Test
	void post_missingTitle_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields[0].field").value("title"));
	}

	@Test
	void post_malformedJson_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"title\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("JSON malformado")));
	}

	@Test
	void post_invalidEnum_400ListingAcceptedValues() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Tarefa\",\"status\":\"FEITO\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("PENDING, IN_PROGRESS, DONE")));
	}

	@Test
	void post_invalidDate_400WithFormatHint() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Tarefa\",\"dueDate\":\"10/12/2030\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("AAAA-MM-DD")));
	}

	@Test
	void post_unknownField_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":99,\"title\":\"Tarefa\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("'id'")));
	}

	@Test
	void post_duplicateTitle_409() throws Exception {
		create("Comprar pao");
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"COMPRAR PAO\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value("Conflict"));
	}

	@Test
	void post_wrongContentType_415() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("title"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415));
	}

	// ---------- GET ----------

	@Test
	void get_emptyList_200() throws Exception {
		mvc.perform(get(URL))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Total-Count", "0"))
				.andExpect(content().json("[]"));
	}

	@Test
	void get_listWithFilters_200() throws Exception {
		create("Tarefa A");
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Tarefa B\",\"status\":\"DONE\",\"priority\":\"HIGH\"}"));

		mvc.perform(get(URL)).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get(URL).param("status", "DONE"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Total-Count", "1"))
				.andExpect(jsonPath("$[0].title").value("Tarefa B"));
		mvc.perform(get(URL).param("priority", "MEDIUM"))
				.andExpect(jsonPath("$[0].title").value("Tarefa A"));
	}

	@Test
	void get_invalidFilter_400() throws Exception {
		mvc.perform(get(URL).param("status", "XYZ"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("Valores aceitos")));
	}

	@Test
	void get_byId_200() throws Exception {
		long id = create("Ler livro");
		mvc.perform(get(URL + "/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.title").value("Ler livro"));
	}

	@Test
	void get_unknownId_404() throws Exception {
		mvc.perform(get(URL + "/9999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Tarefa com id 9999 nao encontrada"));
	}

	@Test
	void get_nonNumericId_400() throws Exception {
		mvc.perform(get(URL + "/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(containsString("'id'")));
	}

	// ---------- PUT ----------

	@Test
	void put_updates_200() throws Exception {
		long id = create("Academia");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content("""
						{"title":"Academia as 7h","status":"IN_PROGRESS","priority":"HIGH"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.title").value("Academia as 7h"))
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.priority").value("HIGH"));
	}

	@Test
	void put_missingStatusAndPriority_400() throws Exception {
		long id = create("Academia");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Academia\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fields", hasSize(2)));
	}

	@Test
	void put_unknownId_404() throws Exception {
		mvc.perform(put(URL + "/9999").contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Nada\",\"status\":\"PENDING\",\"priority\":\"LOW\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void put_titleOfAnotherTask_409() throws Exception {
		create("Primeira");
		long id = create("Segunda");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"primeira\",\"status\":\"PENDING\",\"priority\":\"LOW\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void put_keepOwnTitle_200() throws Exception {
		long id = create("Mesma");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Mesma\",\"status\":\"DONE\",\"priority\":\"LOW\"}"))
				.andExpect(status().isOk());
	}

	// ---------- DELETE ----------

	@Test
	void delete_removes_204Then404() throws Exception {
		long id = create("Temporaria");
		mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent())
				.andExpect(content().string(""));
		mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void delete_unknownId_404() throws Exception {
		mvc.perform(delete(URL + "/9999")).andExpect(status().isNotFound());
	}

	// ---------- General ----------

	@Test
	void unsupportedMethod_405() throws Exception {
		mvc.perform(patch(URL + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405));
	}

	@Test
	void unknownEndpoint_404() throws Exception {
		mvc.perform(get("/api/inexistente"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("Endpoint nao encontrado"));
	}

	// ---------- Screen ----------

	@Test
	void root_servesBasicScreen() throws Exception {
		mvc.perform(get("/index.html"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Minhas tarefas")));
		mvc.perform(get("/app.js")).andExpect(status().isOk());
	}

	// ---------- Documentation ----------

	@Test
	void openApi_describesEveryOperationAndCode() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("API de Tarefas Pessoais"))
				.andExpect(jsonPath("$.paths['/api/tarefas'].get.responses['200']").exists())
				.andExpect(jsonPath("$.paths['/api/tarefas'].post.responses['201']").exists())
				.andExpect(jsonPath("$.paths['/api/tarefas'].post.responses['409']").exists())
				.andExpect(jsonPath("$.paths['/api/tarefas/{id}'].put.responses['404']").exists())
				.andExpect(jsonPath("$.paths['/api/tarefas/{id}'].delete.responses['204']").exists());
	}
}
