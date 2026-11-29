// Pipeline Jenkins déclaratif. Même logique que GitHub Actions et Azure DevOps :
// compiler, tester, analyser, construire l'image, puis déployer après approbation.
// Prérequis côté Jenkins : outils « maven-3.9 » et « jdk-21 » déclarés dans la configuration globale,
// serveur SonarQube « sonarqube » configuré, identifiants « registre-docker » et « github-cliniflow ».
pipeline {
    agent any

    tools {
        maven 'maven-3.9'
        jdk 'jdk-21'
    }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        IMAGE = "ghcr.io/sonnymba/cliniflow-api:${env.GIT_COMMIT}"
    }

    stages {
        stage('Tests') {
            parallel {
                stage('API Java') {
                    steps {
                        dir('backend') {
                            sh 'mvn -B verify'
                        }
                    }
                    post {
                        always {
                            junit 'backend/target/surefire-reports/*.xml, backend/target/failsafe-reports/*.xml'
                            recordCoverage(tools: [[parser: 'JACOCO', pattern: 'backend/target/site/jacoco/jacoco.xml']])
                        }
                    }
                }
                stage('Service de notifications') {
                    steps {
                        dir('notification-service') {
                            sh 'npm ci && npm test && npm run build'
                        }
                    }
                }
                stage('Lambda Python') {
                    steps {
                        dir('lambda-rapports') {
                            sh 'python3 -m pip install -r requirements-dev.txt && python3 -m pytest -q'
                        }
                    }
                }
            }
        }

        stage('Analyse SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('sonarqube') {
                        sh 'mvn -B sonar:sonar'
                    }
                }
            }
        }

        // Le pipeline attend le verdict de SonarQube et s'arrête si la barrière de qualité échoue.
        stage('Barrière de qualité') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Image Docker') {
            when { branch 'main' }
            steps {
                withCredentials([usernamePassword(credentialsId: 'registre-docker',
                        usernameVariable: 'UTILISATEUR', passwordVariable: 'JETON')]) {
                    sh '''
                        echo "$JETON" | docker login ghcr.io -u "$UTILISATEUR" --password-stdin
                        docker build -t "$IMAGE" backend
                        docker push "$IMAGE"
                    '''
                }
            }
        }

        stage('Déploiement en développement') {
            when { branch 'main' }
            steps {
                input message: 'Déployer cette version en développement ?', ok: 'Déployer'
                withCredentials([usernamePassword(credentialsId: 'github-cliniflow',
                        usernameVariable: 'GIT_USER', passwordVariable: 'GIT_TOKEN')]) {
                    sh '''
                        cd k8s/overlays/dev
                        kustomize edit set image ghcr.io/sonnymba/cliniflow-api="$IMAGE"
                        git config user.name "jenkins"
                        git config user.email "jenkins@example.com"
                        git commit -am "deploiement(dev): $IMAGE"
                        git push "https://$GIT_USER:$GIT_TOKEN@github.com/sonnymba/cliniflow.git" HEAD:main
                    '''
                }
            }
        }
    }

    post {
        failure {
            echo "Échec du pipeline ${env.JOB_NAME} n° ${env.BUILD_NUMBER} : consulter les journaux."
        }
    }
}
