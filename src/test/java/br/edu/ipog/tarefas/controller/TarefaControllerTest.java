package br.edu.ipog.tarefas.controller;

import br.edu.ipog.tarefas.repository.TarefaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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

/**
 * Testes de integracao dos endpoints: cada operacao tem casos de sucesso e de falha.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TarefaControllerTest {

	private static final String URL = "/api/tarefas";
	private static final String AMANHA = LocalDate.now().plusDays(1).toString();

	@Autowired
	MockMvc mvc;

	@Autowired
	TarefaRepository repository;

	@BeforeEach
	void limpar() {
		repository.deleteAll();
	}

	private long criar(String titulo) throws Exception {
		MvcResult r = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"" + titulo + "\"}"))
				.andExpect(status().isCreated()).andReturn();
		String location = r.getResponse().getHeader("Location");
		return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
	}

	// ---------- POST ----------

	@Test
	void post_criaTarefaComPadroes_201ComLocation() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
						{"titulo":"  Estudar Spring  ","descricao":"Unidade 2","dataLimite":"%s"}
						""".formatted(AMANHA)))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", startsWith("http://localhost/api/tarefas/")))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.titulo").value("Estudar Spring"))
				.andExpect(jsonPath("$.status").value("PENDENTE"))
				.andExpect(jsonPath("$.prioridade").value("MEDIA"))
				.andExpect(jsonPath("$.atrasada").value(false))
				.andExpect(jsonPath("$.criadaEm").exists());
	}

	@Test
	void post_camposInvalidos_400ComListaDeCampos() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
						{"titulo":"ab","dataLimite":"2000-01-01"}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.caminho").value(URL))
				.andExpect(jsonPath("$.campos", hasSize(2)))
				.andExpect(jsonPath("$.campos[0].campo").value("dataLimite"))
				.andExpect(jsonPath("$.campos[1].campo").value("titulo"));
	}

	@Test
	void post_tituloAusente_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos[0].campo").value("titulo"));
	}

	@Test
	void post_jsonMalformado_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value(containsString("JSON malformado")));
	}

	@Test
	void post_enumInvalido_400ListandoValoresAceitos() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"Tarefa\",\"status\":\"FEITO\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value(containsString("PENDENTE, EM_ANDAMENTO, CONCLUIDA")));
	}

	@Test
	void post_campoNaoPermitido_400() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
						.content("{\"id\":99,\"titulo\":\"Tarefa\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value(containsString("'id'")));
	}

	@Test
	void post_tituloDuplicado_409() throws Exception {
		criar("Comprar pao");
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"COMPRAR PAO\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.erro").value("Conflict"));
	}

	@Test
	void post_contentTypeErrado_415() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("titulo"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415));
	}

	// ---------- GET ----------

	@Test
	void get_listaVazia_200() throws Exception {
		mvc.perform(get(URL))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Total-Count", "0"))
				.andExpect(content().json("[]"));
	}

	@Test
	void get_listaComFiltroDeStatus_200() throws Exception {
		criar("Tarefa A");
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content("{\"titulo\":\"Tarefa B\",\"status\":\"CONCLUIDA\",\"prioridade\":\"ALTA\"}"));

		mvc.perform(get(URL)).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get(URL).param("status", "CONCLUIDA"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Total-Count", "1"))
				.andExpect(jsonPath("$[0].titulo").value("Tarefa B"));
		mvc.perform(get(URL).param("prioridade", "MEDIA"))
				.andExpect(jsonPath("$[0].titulo").value("Tarefa A"));
	}

	@Test
	void get_filtroInvalido_400() throws Exception {
		mvc.perform(get(URL).param("status", "XYZ"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value(containsString("Valores aceitos")));
	}

	@Test
	void get_porId_200() throws Exception {
		long id = criar("Ler livro");
		mvc.perform(get(URL + "/" + id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.titulo").value("Ler livro"));
	}

	@Test
	void get_idInexistente_404() throws Exception {
		mvc.perform(get(URL + "/9999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem").value("Tarefa com id 9999 nao encontrada"));
	}

	@Test
	void get_idNaoNumerico_400() throws Exception {
		mvc.perform(get(URL + "/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value(containsString("'id'")));
	}

	// ---------- PUT ----------

	@Test
	void put_atualizaTarefa_200() throws Exception {
		long id = criar("Academia");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content("""
						{"titulo":"Academia as 7h","status":"EM_ANDAMENTO","prioridade":"ALTA"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Academia as 7h"))
				.andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
				.andExpect(jsonPath("$.prioridade").value("ALTA"));
	}

	@Test
	void put_semStatusEPrioridade_400() throws Exception {
		long id = criar("Academia");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Academia\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos", hasSize(2)));
	}

	@Test
	void put_idInexistente_404() throws Exception {
		mvc.perform(put(URL + "/9999").contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"Nada\",\"status\":\"PENDENTE\",\"prioridade\":\"BAIXA\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void put_tituloDeOutraTarefa_409() throws Exception {
		criar("Primeira");
		long id = criar("Segunda");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"primeira\",\"status\":\"PENDENTE\",\"prioridade\":\"BAIXA\"}"))
				.andExpect(status().isConflict());
	}

	@Test
	void put_mesmoTituloDaPropriaTarefa_200() throws Exception {
		long id = criar("Mesma");
		mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
						.content("{\"titulo\":\"Mesma\",\"status\":\"CONCLUIDA\",\"prioridade\":\"BAIXA\"}"))
				.andExpect(status().isOk());
	}

	// ---------- DELETE ----------

	@Test
	void delete_remove_204EDepois404() throws Exception {
		long id = criar("Temporaria");
		mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent())
				.andExpect(content().string(""));
		mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void delete_idInexistente_404() throws Exception {
		mvc.perform(delete(URL + "/9999")).andExpect(status().isNotFound());
	}

	// ---------- Casos gerais ----------

	@Test
	void metodoNaoSuportado_405() throws Exception {
		mvc.perform(patch(URL + "/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405));
	}

	@Test
	void endpointInexistente_404() throws Exception {
		mvc.perform(get("/api/inexistente"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem").value("Endpoint nao encontrado"));
	}
}
