pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Check version') {
            steps {
                sh ```
                    new=$(grep '^(def version' src/cljc/chili_sintagma/version.cljc | cut -d '"' -f 2)
                    live=$(curl -fsS --max-time 10 https://chilisintagma.com/api/version | cut -d '"' -f 4)
                    echo "New version: $new, live version: ${live:-unknown}"
                    test -n "$new"
                    if [ "$new" = "$live" ]; then
                        echo "Bump version.cljc!"
                        exit 1
                    fi
                ```
            }
        }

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
