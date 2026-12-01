package br.edu.ipog.tarefas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Entidade persistida de uma tarefa pessoal.
 */
@Entity
@Table(name = "tarefas")
public class Tarefa {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String titulo;

	@Column(length = 500)
	private String descricao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusTarefa status;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Prioridade prioridade;

	private LocalDate dataLimite;

	@Column(nullable = false, updatable = false)
	private OffsetDateTime criadaEm;

	@Column(nullable = false)
	private OffsetDateTime atualizadaEm;

	@PrePersist
	void aoCriar() {
		OffsetDateTime agora = OffsetDateTime.now();
		this.criadaEm = agora;
		this.atualizadaEm = agora;
	}

	@PreUpdate
	void aoAtualizar() {
		this.atualizadaEm = OffsetDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public StatusTarefa getStatus() {
		return status;
	}

	public void setStatus(StatusTarefa status) {
		this.status = status;
	}

	public Prioridade getPrioridade() {
		return prioridade;
	}

	public void setPrioridade(Prioridade prioridade) {
		this.prioridade = prioridade;
	}

	public LocalDate getDataLimite() {
		return dataLimite;
	}

	public void setDataLimite(LocalDate dataLimite) {
		this.dataLimite = dataLimite;
	}

	public OffsetDateTime getCriadaEm() {
		return criadaEm;
	}

	public OffsetDateTime getAtualizadaEm() {
		return atualizadaEm;
	}
}
