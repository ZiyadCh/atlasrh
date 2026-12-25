pipeline {
    agent any

    environment {
        DOCKER_IMAGE = "yourdockerhubusername/atlasrh"
        SONAR_PROJECT_KEY = "atlasrh-api"
        SONAR_PROJECT_NAME = "AtlasRH API"
    }

    stages {
        stage('1. Build and Test') {
            steps {
                sh 'mvn clean verify'
            }
        }

        stage('2. JaCoCo Coverage') {
            steps {
                recordCoverage(
                    tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                    id: 'jacoco',
                    name: 'JaCoCo Coverage'
                )
            }
        }

        stage('3. SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQubeServer') {
                    sh """
                        mvn sonar:sonar \
                        -Dsonar.projectKey=${SONAR_PROJECT_KEY} \
                        -Dsonar.projectName="${SONAR_PROJECT_NAME}" \
                        -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                    """
                }
            }
        }

        stage('4. Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('5. Build Docker Image') {
            steps {
                script {
                    env.SHORT_COMMIT = sh(
                        script: 'git rev-parse --short HEAD',
                        returnStdout: true
                    ).trim()
                    sh "docker build -t ${DOCKER_IMAGE}:${env.SHORT_COMMIT} -t ${DOCKER_IMAGE}:latest ."
                }
            }
        }

        stage('6. Publish to Docker Hub') {
            when {
                anyOf {
                    branch 'master'
                    branch 'main'
                    environment name: 'GIT_BRANCH', value: 'origin/master'
                    environment name: 'GIT_BRANCH', value: 'origin/main'
                }
            }
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'dockerhub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_TOKEN'
                )]) {
                    sh '''
                        echo "$DOCKER_TOKEN" | docker login -u "$DOCKER_USER" --password-stdin
                        docker push ${DOCKER_IMAGE}:${SHORT_COMMIT}
                        docker push ${DOCKER_IMAGE}:latest
                        docker logout
                    '''
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }
    }
}
