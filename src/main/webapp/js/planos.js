(() => {
    'use strict';
    // Mesmo backend das contas existentes; em desenvolvimento, use a origem do Tomcat.
    const API = '../api/planos';
    const $ = id => document.getElementById(id);
    async function api(acao = '', opcoes = {}) {
        const r = await fetch(API + (acao ? '?acao=' + encodeURIComponent(acao) : ''), {
            credentials: 'include', cache: 'no-store', ...opcoes
        });
        let d; try { d = await r.json(); } catch { throw new Error(`Resposta inválida do servidor (HTTP ${r.status}).`); }
        if (!r.ok || d.sucesso === false) throw new Error(d.mensagem || 'Erro ao consultar o plano.');
        return d;
    }
    const link = clube => clube ? 'planos-clube.html' : 'planos-atleta.html';
    const nomes = {fotos:'Fotos', videos:'Vídeos', analises:'Análises/mês', oportunidades:'Oportunidades/mês'};
    const atleta = [
        ['START',0,['Cadastro e personalização do perfil','Participação na rede social esportiva','Publicação de 10 fotos','Publicação de 3 vídeos','Curtidas e comentários','Sistema de gamificação','Participação no ranking','Visualização de oportunidades','1 análise de desempenho com IA por mês','Chatbot de suporte com IA']],
        ['PRO',15.90,['Todas as funcionalidades do Start','Publicação de 60 fotos','Publicação de 20 vídeos','Até 5 análises de desempenho com IA por mês','Acompanhamento detalhado da pontuação','Busca de eventos por região']],
        ['ELITE',30.90,['Todas as funcionalidades do Start e Pro','Publicação ilimitada de fotos','Publicação ilimitada de vídeos','Até 15 análises de desempenho com IA por mês','Estatísticas completas de evolução']]
    ];
    const clube = [
        ['START',0,['Publicação de 10 fotos','Publicação de 3 vídeos','Cadastro e personalização do perfil','Acesso ao banco de talentos','Busca de atletas por região','Visualização de perfis','Acesso ao ranking top 10','Participação na rede social','Publicação de 5 oportunidades por mês','Chatbot de suporte']],
        ['PRO',19.90,['Todas as funcionalidades do Start','Publicação de 60 fotos','Publicação de 20 vídeos','Filtros no banco de talentos','Até 15 oportunidades por mês','Acesso completo ao ranking']],
        ['ELITE',39.90,['Todas as funcionalidades do Start e Pro','Publicação ilimitada de fotos','Publicação ilimitada de vídeos','Acesso ilimitado ao banco de talentos','Publicação ilimitada de oportunidades']]
    ];
    const moeda = v => v.toLocaleString('pt-BR',{style:'currency',currency:'BRL'});
    const nome = (isClube,p) => (isClube?'Clube ':'Flow ') + p[0] + p.slice(1).toLowerCase();
    async function paginaPlanos() {
        const area = $('planosGrid').dataset.area;
        const isClube = area === 'CLUBE';
        const planos = isClube ? clube : atleta;
        let estado, selecionado;
        const modal = $('checkoutPlano'), form = $('formPlano');
        const mensagem = $('mensagemPlano');
        function renderizar() {
            $('planoAtual').textContent = estado.nome;
            $('consumoPlano').replaceChildren(...Object.entries(estado.recursos).map(([r,v]) => {
                const el = document.createElement('span'); el.textContent = `${nomes[r]}: ${v.usado} / ${v.limite < 0 ? 'ilimitado' : v.limite}`; return el;
            }));
            $('planosGrid').innerHTML = planos.map(([p,v,recursos]) => `<article class="card plano-card ${p===estado.plano?'destaque':''}"><p class="eyebrow">${p===estado.plano?'PLANO ATUAL':'PLANO '+p}</p><h2>${nome(isClube,p)}</h2><div class="plano-preco">${moeda(v)} <small>/ 30 dias</small></div><ul>${recursos.map(r=>`<li>${r}</li>`).join('')}</ul><button class="btn ${p==='PRO'?'primary':''}" data-plano="${p}" ${p===estado.plano || (v>0&&!estado.pagamentoDisponivel)?'disabled':''}>${p===estado.plano?'Plano ativo':v===0?'Selecionar Start':estado.pagamentoDisponivel?'Assinar plano':'Pagamento indisponível'}</button></article>`).join('');
        }
        function atualizarAviso() {
            $('verificarPagamento').hidden = !estado.pagamentoDisponivel;
            $('avisoPagamento').textContent = estado.modoTeste
                ? 'Mercado Pago em ambiente de teste. Utilize exclusivamente contas e cartões de teste.'
                : 'Pagamento seguro pelo Mercado Pago. Acesso por 30 dias, sem renovação automática.';
        }
        $('planosGrid').addEventListener('click', e=>{
            const btn=e.target.closest('[data-plano]'); if(!btn || btn.disabled) return;
            selecionado=planos.find(p=>p[0]===btn.dataset.plano);
            $('erroCheckout').textContent='';
            $('tituloCheckout').textContent=nome(isClube,selecionado[0])+' · '+moeda(selecionado[1]);
            $('textoCheckout').textContent=selecionado[1]===0
                ? 'Ao ativar o Start, você perde imediatamente o acesso aos recursos pagos. Não há estorno automático.'
                : (estado.modoTeste?'TESTE: use somente dados de teste. ':'')+'Você será direcionado ao Mercado Pago para escolher Pix ou cartão, conforme disponibilidade. Seu plano só será liberado após confirmação do pagamento. Acesso por 30 dias; sem cobrança recorrente.';
            $('confirmarPlano').textContent=selecionado[1]===0?'Ativar Start':'Ir para pagamento';
            modal.showModal();
        });
        $('fecharCheckout').addEventListener('click',()=>modal.close());
        form.addEventListener('submit',async e=>{
            e.preventDefault(); const btn=$('confirmarPlano'); btn.disabled=true;
            try {
                const d=await api('',{method:'POST',headers:{'X-Flow-Checkout':'1'},body:new URLSearchParams({plano:selecionado[0]})});
                if(d.checkoutUrl){ location.assign(d.checkoutUrl); return; }
                modal.close(); mensagem.textContent=d.mensagem; estado=await api(); renderizar(); atualizarAviso();
            } catch(err) { $('erroCheckout').textContent=err.message; }
            finally {btn.disabled=false;}
        });
        const params=new URLSearchParams(location.search);
        async function verificar(ref='') {
            const btn=$('verificarPagamento'); btn.disabled=true;
            mensagem.textContent='Verificando pagamento...';
            try {
                const d=await api('verificar',{method:'POST',headers:{'X-Flow-Checkout':'1'},body:new URLSearchParams({referencia:ref})});
                estado=await api(); renderizar(); atualizarAviso(); mensagem.textContent=d.mensagem;
            } catch(e){mensagem.textContent=e.message;}
            finally {btn.disabled=false;}
        }
        $('verificarPagamento').addEventListener('click',()=>verificar(params.get('pedido')||''));
        try {
            estado=await api(); if(estado.tipo!==area){location.replace(link(estado.tipo==='CLUBE'));return;}
            renderizar(); atualizarAviso();
            if(params.has('pedido') && estado.pagamentoDisponivel) await verificar(params.get('pedido'));
        } catch(e){mensagem.textContent=e.message;}
    }
    function aviso(el,texto,isClube=false){
        el.replaceChildren(document.createTextNode(texto+' ')); const a=document.createElement('a');a.href=link(isClube);a.textContent='Ver planos ↗';el.append(a);
    }
    async function detalhes(id,acao,titulo,minimo,estado){
        const alvo=$(id); if(!alvo)return;
        const h=document.createElement('h3');h.textContent=titulo;alvo.replaceChildren(h);
        const corpo=document.createElement('div');alvo.append(corpo);
        if(['START','PRO','ELITE'].indexOf(estado.plano)<minimo){aviso(corpo,'🔒 Disponível a partir do Flow '+(minimo===1?'Pro.':'Elite.'));return;}
        try{
            const dados=await api(acao);
            if(!dados.length){corpo.textContent='Ainda não há registros.';return;}
            const tabela=document.createElement('table');tabela.className='table';
            const linhas=acao==='pontuacao' ? [['Ação','Eventos','XP'],...dados.map(d=>[d.acao,d.eventos,d.xp])] : (()=>{
                const chaves=[...new Set(dados.flatMap(d=>Object.keys(d.estatisticas||{})))];
                return [['Data','Nota',...chaves],...dados.map(d=>[new Date(d.data).toLocaleDateString('pt-BR'),d.nota??'—',...chaves.map(k=>typeof d.estatisticas?.[k]==='object'?JSON.stringify(d.estatisticas[k]):d.estatisticas?.[k]??'—')])];
            })();
            linhas.forEach((linha,i)=>{const tr=document.createElement('tr');linha.forEach(v=>{const td=document.createElement(i===0?'th':'td');td.textContent=v;tr.append(td);});tabela.append(tr);});corpo.append(tabela);
        }catch(e){corpo.textContent=e.message;}
    }
    async function restricoes(){
        const pagina=location.pathname.split('/').pop();
        if(!['banco-talentos.html','ranking.html','gamificacao.html','desempenho.html','agenda.html'].includes(pagina))return;
        try{
            const estado=await api();const start=estado.plano==='START';
            if(start && pagina==='banco-talentos.html'){
                document.querySelectorAll('#posicao,#categoria,#idade,#filtrosCaracteristicas input').forEach(el=>{el.disabled=true;el.title='Disponível no Clube Pro ou Elite';});
                aviso($('avisoPlano'),'🔒 Filtros avançados: Clube Pro ou Elite.',true);
            }
            if(start && pagina==='ranking.html'){
                document.querySelectorAll('.filtro-btn:not([data-tipo="GERAL"]),#selectCategoria,#selectPosicao').forEach(el=>el.disabled=true);
                aviso($('avisoPlano'),'Seu plano inclui o ranking geral Top 10.',true);
            }
            if(start && pagina==='agenda.html')aviso($('avisoPlano'),'🔒 Busca regional de eventos: Flow Pro ou Elite.');
            if(pagina==='gamificacao.html')await detalhes('pontuacaoPlano','pontuacao','Acompanhamento detalhado da pontuação',1,estado);
            if(pagina==='desempenho.html')await detalhes('evolucaoPlano','evolucao','Estatísticas de evolução',2,estado);
        }catch(e){const el=$('avisoPlano')||$('pontuacaoPlano')||$('evolucaoPlano');if(el)el.textContent=e.message;}
    }
    document.addEventListener('DOMContentLoaded',()=>{$('planosGrid')?paginaPlanos():restricoes();});
})();
