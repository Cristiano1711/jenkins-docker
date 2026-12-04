# Roteiro dos slides — Jenkins com Docker

> Público: colegas/chefe que já conhecem Jenkins. Tom: objetivo, mas sem pular passos.
> Cada slide tem **Conteúdo** (o que vai na tela) e **Fala** (notas do apresentador).
> Trechos de código abaixo são os arquivos reais do repositório: copie e cole nos slides.
> Itens entre `[colchetes]` precisam ser preenchidos por você.

---

## 1. Capa
**Conteúdo**
- Título: **Jenkins + Docker: build e testes em containers isolados**
- Subtítulo: Adaptando um pipeline Jenkins para rodar cada etapa em seu próprio container
- Autor(es): **[Cristiano Cardoso + nome da dupla, se houver]**
- Disciplina / data de entrega: 07/12/2026

**Fala:** "Vou mostrar como sair de um pipeline que roda tudo direto no Jenkins para um em que build e teste rodam em containers Docker separados."

---

## 2. O que vamos ver
**Conteúdo**
1. Estratégia anterior e seus problemas
2. Nova arquitetura com Docker
3. O projeto (Java + JUnit)
4. Os arquivos Docker de cada etapa
5. O Jenkins rodando em Docker
6. O Jenkinsfile
7. Demonstração: Cenário 1 (tudo certo) e Cenário 2 (deu ruim)
8. Lições aprendidas

---

## 3. Antes: build e teste direto no agente Jenkins
**Conteúdo**
- Diagrama: `Jenkins` → (Maven + JDK instalados no próprio Jenkins) → build → testes
- Tudo no mesmo ambiente, uma única máquina

**Fala:** *(ajuste ao que você fez na atividade anterior)* "Na estratégia anterior, o Jenkins executava build e testes com as ferramentas instaladas nele mesmo."

---

## 4. Por que mudar?
**Conteúdo**
- ❌ Ferramentas (JDK, Maven) instaladas e versionadas dentro do Jenkins
- ❌ "Na minha máquina funciona": ambiente varia entre agentes
- ❌ Etapas compartilham o mesmo ambiente (lixo de uma etapa vaza para a outra)
- ✅ Com Docker: ambiente descrito em arquivo, descartável e idêntico a cada execução
- ✅ Cada etapa isolada: um container para build, outro para teste

---

## 5. Nova arquitetura
**Conteúdo** (desenhe como diagrama de caixas)
```
Sua máquina (Docker Desktop)
 └─ Container: jenkins-docker (porta 8081)
      │  usa o Docker do host via /var/run/docker.sock
      ├─ Etapa BUILD → container conversor-build  (mvn compile)
      └─ Etapa TEST  → container conversor-test   (mvn test)
GitHub ──(checkout)──► Jenkins
```
**Fala:** "O Jenkins é um container. Quando o pipeline chega numa etapa, ele pede ao Docker do host para subir um container novo só para aquela etapa. Terminou, o container é descartado."

---

## 6. O projeto
**Conteúdo**
- Java 17 + Maven + JUnit 5 — conversor de temperatura (2 métodos)
- Repositório: `https://github.com/Cristiano1711/jenkins-docker`

```java
public class Conversor {
    /** Fahrenheit -> Celsius */
    public static double fahrenheitParaCelsius(double f) {
        return (f - 32) * 5.0 / 9.0;
    }
    /** Celsius -> Fahrenheit */
    public static double celsiusParaFahrenheit(double c) {
        return c * 9.0 / 5.0 + 32;
    }
}
```

---

## 7. Os testes (4 casos)
**Conteúdo**
| Teste | Entrada | Esperado |
|---|---|---|
| F→C congelamento | 32 °F | 0 °C |
| F→C ebulição | 212 °F | 100 °C |
| C→F corpo humano | 37 °C | 98,6 °F |
| C→F zero | 0 °C | 32 °F |

```java
@Test
void fahrenheitParaCelsius_pontoDeCongelamento() {
    assertEquals(0.0, Conversor.fahrenheitParaCelsius(32), 0.001);
}
```

---

## 8. Estrutura do repositório
**Conteúdo**
```
jenkins-docker/
├─ app/                        # código Java + pom.xml
├─ Dockerfile.build            # imagem da etapa BUILD
├─ docker-compose.build.yml    # serviço da etapa BUILD
├─ Dockerfile.test             # imagem da etapa TEST
├─ docker-compose.test.yml     # serviço da etapa TEST
├─ Jenkinsfile                 # pipeline
├─ jenkins/Dockerfile          # Jenkins com Docker CLI
└─ docker-compose.jenkins.yml  # sobe o Jenkins
```

---

## 9. Etapa BUILD — arquivos Docker
**Conteúdo**

`Dockerfile.build`
```dockerfile
FROM maven:3.9-eclipse-temurin-17
WORKDIR /app
COPY app/ /app/
CMD ["mvn", "-B", "-q", "clean", "compile"]
```
`docker-compose.build.yml`
```yaml
services:
  build:
    build:
      context: .
      dockerfile: Dockerfile.build
    container_name: conversor-build
```
**Fala:** "A imagem traz JDK e Maven. O código entra por COPY e o comando só compila. Se não compilar, o container sai com erro e o estágio falha."

---

## 10. Etapa TEST — arquivos Docker
**Conteúdo**

`Dockerfile.test`
```dockerfile
FROM maven:3.9-eclipse-temurin-17
WORKDIR /app
COPY app/ /app/
CMD ["mvn", "-B", "test"]
```
`docker-compose.test.yml`
```yaml
services:
  test:
    build:
      context: .
      dockerfile: Dockerfile.test
    container_name: conversor-test
```
**Fala:** "Mesma base, mas é *outro* container, outra imagem e outro comando. Nada do container de build é reaproveitado."

---

## 11. Decisão de projeto: COPY em vez de volume
**Conteúdo**
- Problema: o Jenkins roda *dentro* de um container e pede ao Docker do **host** para criar os containers das etapas
- Um volume `./app:/app` apontaria para um caminho do Jenkins que **não existe no host** → pasta vazia
- Solução: `COPY app/ /app/` no Dockerfile — o Docker envia o contexto de build para o daemon, sem depender de caminhos
- Bônus: reforça o isolamento (cada container tem sua própria cópia do código)

---

## 12. Jenkins rodando em Docker
**Conteúdo**

`jenkins/Dockerfile`
```dockerfile
FROM jenkins/jenkins:lts-jdk17
USER root
RUN apt-get update && apt-get install -y ca-certificates curl gnupg \
 && ... (repositório da Docker) ... \
 && apt-get install -y docker-ce-cli docker-compose-plugin
USER jenkins
```
`docker-compose.jenkins.yml`
```yaml
services:
  jenkins:
    build: ./jenkins
    container_name: jenkins-docker
    user: root
    ports: ["8081:8080", "50001:50000"]
    volumes:
      - jenkins_home:/var/jenkins_home
      - /var/run/docker.sock:/var/run/docker.sock
volumes:
  jenkins_home:
```
**Fala:** "Instalamos só o *cliente* Docker dentro do Jenkins. O socket montado faz esse cliente conversar com o Docker do host. Usei a porta 8081 porque a 8080 já estava ocupada por outro Jenkins."

---

## 13. O Jenkinsfile
**Conteúdo**
```groovy
pipeline {
  agent any
  stages {
    stage('Checkout') { steps { checkout scm } }
    stage('Build (container Docker)') {
      steps {
        sh 'docker compose -f docker-compose.build.yml build'
        sh 'docker compose -f docker-compose.build.yml run --rm build'
      }
    }
    stage('Test (outro container Docker)') {
      steps {
        sh 'docker compose -f docker-compose.test.yml build'
        sh 'docker compose -f docker-compose.test.yml run --rm test'
      }
    }
  }
  post { always { /* docker compose ... down --remove-orphans */ } }
}
```
**Fala:** "Cada estágio chama o compose da sua etapa. `run --rm` sobe o container, espera terminar e o remove. O código de saída do container vira o resultado do estágio."

---

## 14. Configurando o job no Jenkins
**Conteúdo** (prints da tela)
1. Novo item → **Pipeline**
2. Definition: **Pipeline script from SCM**
3. SCM: **Git** → `https://github.com/Cristiano1711/jenkins-docker.git`
4. Branch: `*/main` · Script Path: `Jenkinsfile`

---

## 15. Cenário 1 — tudo certo ✅
**Conteúdo**
- Job disparado manualmente (Construir agora)
- Build: container sobe, compila, termina
- Test: **outro** container sobe, roda 4 testes: `Tests run: 4, Failures: 0`
- Resultado: **SUCCESS**
- 🎬 Vídeo: **[link do vídeo cenario1-tudo-certo.mp4]**
- Print: gráfico de estágios todo verde + `docker ps` com os containers

---

## 16. Cenário 2 — deu ruim 💥
**Conteúdo**
- Erro introduzido: removido um `;` em `Conversor.java`
- Build falha: `COMPILATION ERROR ... ';' expected`
- Estágio Test **não executa** (nem o container sobe)
- Resultado: **FAILURE**
- 🎬 Vídeo: **[link do vídeo cenario2-falha-compilacao.mp4]**
- Print: estágio Build vermelho + log do erro

---

## 17. Evidência do isolamento
**Conteúdo**
- Containers com nomes e IDs diferentes: `...-build-run-...` e `...-test-run-...`
- Nunca rodam ao mesmo tempo: o de build termina antes do de teste subir
- Cada um é removido ao final (`--rm` + `down`)
- Print: janela de `docker ps` mostrando `[BUILD]` e depois `[TEST]`

---

## 18. Problemas que apareceram (e como resolvi)
**Conteúdo**
| Problema | Solução |
|---|---|
| Porta 8080 já usada por outro Jenkins | Novo Jenkins na 8081 |
| Volume do compose não enxerga o workspace do Jenkins | `COPY` no Dockerfile |
| Jenkins precisa falar com o Docker | Docker CLI no Jenkins + `docker.sock` montado |
| Dependências do Maven baixadas a cada execução | Ver próximos passos (cache) |

---

## 19. Cuidados
**Conteúdo**
- ⚠️ Montar `docker.sock` dá ao Jenkins poder de **root no host** — ok em máquina local de estudo; em produção, usar agentes dedicados / Docker-in-Docker rootless
- Fixar versões das imagens (`maven:3.9-eclipse-temurin-17`) para builds reproduzíveis
- Não colocar segredos nos Dockerfiles

---

## 20. Próximos passos
**Conteúdo**
- Cache do Maven em volume nomeado (builds mais rápidos)
- Publicar relatórios JUnit no Jenkins (`junit 'target/surefire-reports/*.xml'`)
- Gatilho automático por webhook do GitHub
- Agentes Docker via plugin *Docker Pipeline* (`agent { docker { image ... } }`)

---

## 21. Conclusão e links
**Conteúdo**
- Cada etapa do pipeline = um container descartável com seu próprio ambiente
- Falha em uma etapa interrompe as seguintes, sem contaminar o Jenkins
- 🔗 Repositório: https://github.com/Cristiano1711/jenkins-docker
- 🎬 Vídeo Cenário 1: **[link]**
- 🎬 Vídeo Cenário 2: **[link]**
- Obrigado! Perguntas?

---

### Checklist de entrega
- [ ] Título do trabalho com o nome de **todos** os integrantes (se for em dupla, só um submete)
- [ ] Vídeos enviados ao Drive/YouTube (acesso por link) e links nos slides 15, 16 e 21
- [ ] Prints: Jenkins (estágios verdes e vermelhos), `docker ps`, configuração do job
- [ ] Ajustar o slide 3 ao que foi feito na atividade anterior
- [ ] Entregar até **07/12/2026**
