# Jenkins + Docker: build e teste em containers isolados

Projeto: conversor de temperatura (Java 17 + Maven + JUnit 5), 2 metodos e 4 testes.

## Subir o Jenkins local
    docker compose -f docker-compose.jenkins.yml up -d --build
    docker exec jenkins-docker cat /var/jenkins_home/secrets/initialAdminPassword
Abra http://localhost:8081, instale os plugins sugeridos.

## Criar o job
Novo item > Pipeline > "Pipeline script from SCM" > Git > URL do seu repo GitHub > branch `main` > Script Path `Jenkinsfile`.

## Cenario 1 (tudo certo)
Build Now em `main`: Build e Test verdes.

## Cenario 2 (falha de compilacao)
Edite `app/src/main/java/br/conversor/Conversor.java` (ex.: remova um `;`), faca commit/push e rode Build Now.
O stage Build falha e o stage Test nem executa. Depois reverta o erro.

## Por que os containers sao isolados
Cada etapa tem seu Dockerfile + docker-compose proprio; o codigo entra via COPY (nada compartilhado entre os containers),
e o Jenkins fala com o Docker do host via /var/run/docker.sock.
