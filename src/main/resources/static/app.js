// Tela basica da API de tarefas. JS puro, sem framework.
// Seguranca: todo dado vindo da API entra na pagina via textContent (nunca innerHTML).
'use strict';

const API = '/api/tarefas';
const $ = (id) => document.getElementById(id);

const form = $('form');
const erroBox = $('erro');

// ---------- HTTP ----------

async function chamar(metodo, url, corpo) {
	const opcoes = { method: metodo, headers: { Accept: 'application/json' } };
	if (corpo !== undefined) {
		opcoes.headers['Content-Type'] = 'application/json';
		opcoes.body = JSON.stringify(corpo);
	}
	const resp = await fetch(url, opcoes);
	const texto = await resp.text();
	const dados = texto ? JSON.parse(texto) : null;
	registrar(metodo, url, corpo, resp, dados);
	if (!resp.ok) {
		throw dados || { status: resp.status, message: resp.statusText };
	}
	return dados;
}

function registrar(metodo, url, corpo, resp, dados) {
	const linhas = [`${metodo} ${url}`];
	if (corpo !== undefined) linhas.push(JSON.stringify(corpo, null, 2));
	linhas.push('', `-> ${resp.status} ${resp.statusText}`);
	const location = resp.headers.get('Location');
	if (location) linhas.push(`Location: ${location}`);
	const total = resp.headers.get('X-Total-Count');
	if (total) linhas.push(`X-Total-Count: ${total}`);
	if (dados) linhas.push(JSON.stringify(dados, null, 2));
	$('log').textContent = linhas.join('\n');
}

// ---------- Erros ----------

function mostrarErro(e) {
	erroBox.replaceChildren();
	const titulo = document.createElement('strong');
	titulo.textContent = e.status ? `${e.status} - ${e.message}` : 'Falha de rede: a API esta no ar?';
	erroBox.append(titulo);
	if (Array.isArray(e.fields)) {
		const ul = document.createElement('ul');
		for (const f of e.fields) {
			const li = document.createElement('li');
			li.textContent = `${f.field}: ${f.reason}`;
			ul.append(li);
		}
		erroBox.append(ul);
	}
	erroBox.hidden = false;
}

function limparErro() {
	erroBox.hidden = true;
	erroBox.replaceChildren();
}

// ---------- Lista ----------

async function carregar() {
	const params = new URLSearchParams();
	if ($('filtro-status').value) params.set('status', $('filtro-status').value);
	if ($('filtro-priority').value) params.set('priority', $('filtro-priority').value);
	const url = params.size ? `${API}?${params}` : API;
	try {
		const tarefas = await chamar('GET', url);
		desenhar(tarefas);
	} catch (e) {
		mostrarErro(e);
	}
}

function desenhar(tarefas) {
	const lista = $('lista');
	lista.replaceChildren();
	$('total').textContent = `(${tarefas.length})`;
	$('vazio').hidden = tarefas.length > 0;
	const modelo = $('item');
	for (const t of tarefas) {
		const li = modelo.content.firstElementChild.cloneNode(true);
		li.classList.toggle('feita', t.status === 'DONE');
		li.querySelector('.titulo').textContent = t.title;
		li.querySelector('.descricao').textContent = t.description || '';
		li.querySelector('.status').textContent = t.status;
		li.querySelector('.status').dataset.valor = t.status;
		li.querySelector('.prioridade').textContent = t.priority;
		li.querySelector('.prioridade').dataset.valor = t.priority;
		li.querySelector('.data').textContent = t.dueDate ? `ate ${t.dueDate}` : 'sem data';
		li.querySelector('.atrasada').hidden = !t.overdue;
		li.querySelector('.editar').addEventListener('click', () => editar(t));
		ligarExcluir(li.querySelector('.excluir'), t);
		lista.append(li);
	}
}

// Exclusao em dois cliques, sem dialogo do navegador.
function ligarExcluir(botao, t) {
	let armado = false;
	botao.addEventListener('click', async () => {
		if (!armado) {
			armado = true;
			botao.textContent = 'Confirmar?';
			setTimeout(() => { armado = false; botao.textContent = 'Excluir'; }, 3000);
			return;
		}
		try {
			await chamar('DELETE', `${API}/${t.id}`);
			if ($('id').value === String(t.id)) sairDaEdicao();
			limparErro();
			carregar();
		} catch (e) {
			mostrarErro(e);
		}
	});
}

// ---------- Formulario ----------

function editar(t) {
	$('id').value = t.id;
	$('title').value = t.title;
	$('description').value = t.description || '';
	$('status').value = t.status;
	$('priority').value = t.priority;
	$('dueDate').value = t.dueDate || '';
	$('titulo-form').textContent = `Editando tarefa #${t.id}`;
	$('salvar').textContent = 'Salvar (PUT)';
	$('cancelar').hidden = false;
	limparErro();
	$('title').focus();
}

function sairDaEdicao() {
	form.reset();
	$('id').value = '';
	$('titulo-form').textContent = 'Nova tarefa';
	$('salvar').textContent = 'Criar';
	$('cancelar').hidden = true;
}

form.addEventListener('submit', async (ev) => {
	ev.preventDefault();
	const corpo = {
		title: $('title').value,
		description: $('description').value || null,
		status: $('status').value,
		priority: $('priority').value,
		dueDate: $('dueDate').value || null,
	};
	const id = $('id').value;
	try {
		if (id) {
			await chamar('PUT', `${API}/${id}`, corpo);
		} else {
			await chamar('POST', API, corpo);
		}
		limparErro();
		sairDaEdicao();
		carregar();
	} catch (e) {
		mostrarErro(e);
	}
});

$('cancelar').addEventListener('click', () => { sairDaEdicao(); limparErro(); });
$('filtro-status').addEventListener('change', carregar);
$('filtro-priority').addEventListener('change', carregar);

carregar();
