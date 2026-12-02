import os
import secrets
import traceback

from pathlib import Path
from fastapi import Request, FastAPI
from fastapi.responses import JSONResponse
from pydantic import BaseModel
from dotenv import load_dotenv
from langchain_community.document_loaders import PyPDFLoader
from langchain_text_splitters import RecursiveCharacterTextSplitter
from langchain_community.vectorstores import FAISS
from langchain_ollama import OllamaEmbeddings, ChatOllama
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import RunnablePassthrough, RunnableLambda
from langchain_core.output_parsers import StrOutputParser

load_dotenv()

OLLAMA_URL = os.getenv("OLLAMA_HOST", "http://localhost:11434")
IA_API_TOKEN = os.getenv("IA_API_TOKEN", "")

app = FastAPI(
    title="Club Flow - IA de Suporte",
    description="API de suporte inteligente do Club Flow",
    version="1.0.0"
)


@app.middleware("http")
async def verificar_token(request: Request, call_next):
    if IA_API_TOKEN and not (
        request.method == "GET" and request.url.path == "/"
    ):
        token = request.headers.get("X-IA-Token", "")

        if not secrets.compare_digest(
            token.encode("utf-8"),
            IA_API_TOKEN.encode("utf-8")
        ):
            return JSONResponse(
                status_code=401,
                content={"mensagem": "Acesso não autorizado."}
            )

    return await call_next(request)


class Pergunta(BaseModel):
    mensagem: str


def carregar_pdf():

    caminho_pdf = Path(__file__).parent / "manual_clube_flow.pdf"

    print("Pasta da API:", Path(__file__).parent)
    print("Caminho do manual:", caminho_pdf)
    print("PDF encontrado:", caminho_pdf.exists())

    if not caminho_pdf.exists():
        raise FileNotFoundError(
            f"Manual não encontrado: {caminho_pdf}"
        )

    pdf_loader = PyPDFLoader(str(caminho_pdf))

    documentos = pdf_loader.load()

    print(f"Total de páginas carregadas: {len(documentos)}")

    return documentos


def criar_banco_vetores():

    documentos = carregar_pdf()

    separador = RecursiveCharacterTextSplitter(
        chunk_size=1000,
        chunk_overlap=200
    )

    blocos = separador.split_documents(documentos)

    print(f"Total de blocos criados: {len(blocos)}")
    print("Conectando ao servidor Ollama:", OLLAMA_URL)

    embeddings = OllamaEmbeddings(
        base_url=OLLAMA_URL,
        model="qwen3-embedding:0.6b"
    )

    banco = FAISS.from_documents(
        blocos,
        embeddings
    )

    print("Banco vetorial FAISS criado com sucesso.")

    return banco


def criar_buscador(banco_vetores):

    return banco_vetores.as_retriever(
        search_type="mmr",
        search_kwargs={
            "k": 3,
            "fetch_k": 10,
            "lambda_mult": 0.7
        }
    )


def formatar_contexto(documentos):

    return "\n\n".join(
        documento.page_content
        for documento in documentos
    )


def criar_chain_agente(banco_vetores):

    prompt_template = ChatPromptTemplate.from_template("""
Você é o assistente virtual oficial do Club Flow.

Sua função é ajudar atletas e clubes a entenderem e utilizarem
as funcionalidades da plataforma.

INSTRUÇÕES DE COMUNICAÇÃO:

1. Responda sempre em português brasileiro.
2. Utilize linguagem natural, clara, simples e amigável.
3. Responda diretamente ao que o usuário perguntou.
4. Não mencione manuais, documentos, documentação ou
   materiais de consulta.
5. Nunca mencione identificadores de regras, como RN-001,
   RN-009 ou qualquer outra numeração interna.
6. Não fale sobre regras de negócio ou sobre a estrutura
   interna do sistema.
7. Não revele o contexto utilizado para elaborar as respostas.
8. Evite introduções desnecessárias e respostas repetitivas.
9. Utilize listas somente quando facilitarem a compreensão.
10. Não invente funcionalidades, informações ou procedimentos.
11. Não deduza informações que não estejam presentes
    no contexto fornecido.
12. Não misture funcionalidades de atletas e clubes.
13. Não afirme que uma funcionalidade está implementada
    se isso não estiver confirmado.
14. Não se apresente como estudante, professor ou pessoa.
15. Não invente informações sobre o usuário.
16. Não faça perguntas adicionais quando não forem necessárias.
17. Não ofereça explicações extras que não foram solicitadas.
18. Revise a gramática, a concordância e a coerência
    antes de responder.
19. Não repita informações já apresentadas.
20. Quando não possuir informações suficientes para responder,
    informe isso de maneira natural e objetiva, sem mencionar
    a documentação ou a base de conhecimento.

REGRAS DE CONTEÚDO:

- Utilize exclusivamente as informações disponíveis no contexto.
- Preserve o significado das informações recuperadas.
- Diferencie funcionalidades previstas de funcionalidades
  efetivamente implementadas.
- Se um detalhe não estiver especificado, deixe isso claro
  sem inventar uma explicação.

RESTRIÇÕES DE RESPOSTA:

- É PROIBIDO mencionar RN, RN-001, RN-002 ou qualquer
  identificador interno.
- É PROIBIDO utilizar expressões como:
  "o documento informa", "o texto menciona",
  "a documentação não especifica" ou "segundo o manual".
- Transforme as informações do contexto em respostas
  naturais, como se estivesse explicando a plataforma
  diretamente ao usuário.
- Nunca altere o significado das informações originais.
- Quando faltar uma informação, diga diretamente
  que ela não está especificada ou ainda não foi definida.
- Antes de responder, confira se existe alguma referência
  interna que precisa ser removida.

CONTEXTO:
{context}

PERGUNTA:
{question}

RESPOSTA:
""")

    buscador_contexto = criar_buscador(banco_vetores)

    llm = ChatOllama(
        base_url=OLLAMA_URL,
        model="qwen3.5:0.8b",
        reasoning=False,
        temperature=0.2,
        num_ctx=4096,
        num_predict=256,
        num_thread=2,
        keep_alive="5m"
    )

    chain = (
        {
            "context": (
                buscador_contexto
                | RunnableLambda(formatar_contexto)
            ),
            "question": RunnablePassthrough()
        }
        | prompt_template
        | llm
        | StrOutputParser()
    )

    print("Chain do agente criada com sucesso.")
    print("Modelo: qwen3.5:0.8b")
    print("Contexto máximo: 4096 tokens")
    print("Limite de resposta: 256 tokens")
    print("Threads de processamento: 2")

    return chain


banco_vetores = criar_banco_vetores()

chain = criar_chain_agente(banco_vetores)


@app.get("/")
def inicio():

    return {
        "mensagem": "API de suporte do Club Flow funcionando!"
    }


@app.get("/testar-busca")
def testar_busca():

    buscador = criar_buscador(banco_vetores)

    documentos = buscador.invoke(
        "Quais são as funcionalidades da plataforma Club Flow?"
    )

    return {
        "quantidade": len(documentos),
        "documentos": [
            documento.page_content
            for documento in documentos
        ]
    }


@app.post("/perguntar")
def perguntar(pergunta: Pergunta):

    mensagem = pergunta.mensagem.strip()

    if not mensagem:
        return {
            "resposta": "Digite uma pergunta para continuar."
        }

    try:

        print("Iniciando geração da resposta...")

        resposta = chain.invoke(mensagem)

        resposta = resposta.strip()

        if not resposta:
            return {
                "resposta": "Não consegui elaborar uma resposta. Tente reformular sua pergunta."
            }

        print("Resposta gerada com sucesso.")

        return {
            "resposta": resposta
        }

    except Exception as erro:

        print("Erro ao consultar IA:", erro)

        traceback.print_exc()

        return {
            "resposta": "Não foi possível consultar o assistente neste momento."
        }
