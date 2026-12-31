pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Test') {
            steps {
                sh 'npm ci'
                sh 'npm test'
                sh 'lein test'
            }
        }

        stage ('Build jar') {
            steps {
                sh 'npm run release'
                sh 'lein uberjar'
            }
        }
    }

    post {
        success {
            archiveArtifacts 'target/uberjar/chili-sintagma.jar'
        }
    }
}
