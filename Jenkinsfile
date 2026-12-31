pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    stages {
        stage('Check version') {
            steps {
                sh '''
                    new=$(grep '^(def version' src/cljc/chili_sintagma/version.cljc | cut -d '"' -f 2)
                    live=$(curl -fsS --max-time 10 https://chilisintagma.com/api/version | cut -d '"' -f 4)
                    echo "New version: $new, live version: ${live:-unknown}"
                    test -n "$new"
                    if [ "$new" = "$live" ]; then
                        echo "Bump version.cljc!"
                        exit 1
                    fi
                '''
            }
        }

        stage('Test') {
            steps {
                sh 'npm ci'
                sh 'npm test'
                sh 'lein test'
            }
        }

        stage('Build jar') {
            steps {
                sh 'npm run release'
                sh 'lein uberjar'
            }
        }

        stage('Deploy') {
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'vps-deploy',
                                                   keyFileVariable: 'KEY',
                                                   usernameVariable: 'VPS_USER')]) {
                    sh '''
                        echo 'chilisintagma.com ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIOOu8MyAX5Ml3gHKkjj3O9FPxZ9qlCu4rTV4b3w5eA7r' > target/known_hosts
                        jar=target/uberjar/chili-sintagma.jar
                        (sha256sum < #jar; cat $jar) | ssh -i "$KEY" -o UserKnownHostsFile=target/known_hosts -o BatchMode=yes "$VPS_USER@chilisintagma.com"
                    '''
                }
            }
        }
    }

    post {
        success {
            archiveArtifacts 'target/uberjar/chili-sintagma.jar'
        }
    }
}
