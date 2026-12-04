pipeline {
    agent any
    options { timestamps() }
    stages {
        stage('Checkout') {
            steps { checkout scm }
        }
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
    post {
        always {
            sh 'docker compose -f docker-compose.build.yml down --remove-orphans || true'
            sh 'docker compose -f docker-compose.test.yml down --remove-orphans || true'
        }
    }
}
