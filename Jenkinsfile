// Pipeline Jenkins déclaratif. Même logique que GitHub Actions et Azure DevOps :
// compiler, tester, analyser, construire l'image, puis déployer après approbation.
// Prérequis côté Jenkins : outils « jdk-21 » et « node-22 » (Maven passe par ./mvnw) déclarés dans la configuration globale,
// serveur SonarQube « sonarqube » configuré, identifiants « registre-docker » et « github-cliniflow ».
pipeline {
    agent any

    tools {
        jdk 'jdk-21'
        nodejs 'node-22'
    }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    environment {
        IMAGE = "ghcr.io/mbasonny/cliniflow-api:${env.GIT_COMMIT}"
    }

    stages {
        stage('Tests') {
            parallel {
                // Un seul réacteur Maven : contrats, Lambda Java, API (Testcontainers) et service de notifications.
                stage('Java (Maven)') {
                    steps {
                        sh './mvnw -B verify'
                    }
                    post {
                        always {
                            junit '**/target/surefire-reports/*.xml, **/target/failsafe-reports/*.xml'
                            recordCoverage(tools: [[parser: 'JACOCO', pattern: 'backend/target/site/jacoco/jacoco.xml']])
                        }
                    }
                }
                stage('Angular') {
                    steps {
                        dir('frontend') {
                            sh 'npm ci && npm run test:ci && npx ng build'
                        }
                    }
                }
            }
        }

        stage('Analyse SonarQube') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh './mvnw -B -DskipTests sonar:sonar'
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
                        docker build -f backend/Dockerfile -t "$IMAGE" .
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
                        kustomize edit set image ghcr.io/mbasonny/cliniflow-api="$IMAGE"
                        git config user.name "jenkins"
                        git config user.email "jenkins@example.com"
                        git commit -am "deploiement(dev): $IMAGE"
                        git push "https://$GIT_USER:$GIT_TOKEN@github.com/mbasonny/cliniflow.git" HEAD:main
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
