pipeline {
    agent any

    stages {
        stage ('Build jar') {
            steps {
                sh 'npm ci'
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
