
pipeline {
    agent any

    parameters {
        choice(
            name: 'ENVIRONMENT',
            choices: ['dev', 'test'],
            description: 'Select deployment environment'
        )
    }

    environment {
        DEPLOY_DIR = '/var/jenkins_home/deploy/library'
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                sh 'mvn clean compile'
            }
        }

        stage('Static Analysis') {
            steps {
                sh 'mvn checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn test'
            }
        }

        stage('Package') {
            steps {
                sh 'mvn package -DskipTests'
            }
        }

        stage('Verify JAR') {
            steps {
                sh '''
                    test -f target/library-1.0-SNAPSHOT.jar
                    echo "JAR_CREATED"
                '''
            }
        }

        stage('Dependencies') {
            steps {
                sh 'mvn dependency:tree'
            }
        }

        stage('Backup') {
            steps {
                sh '''
                    mkdir -p "$DEPLOY_DIR"

                    if [ -f "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar" ]; then
                        cp "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar" \
                           "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar.backup"
                        echo "BACKUP_CREATED"
                    else
                        echo "NO_PREVIOUS_VERSION"
                    fi
                '''
            }
        }

        stage('Deploy') {
            steps {
                sh '''
                    mkdir -p "$DEPLOY_DIR/config"

                    cp target/library-1.0-SNAPSHOT.jar \
                       "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar"

                    cp config/dev.properties "$DEPLOY_DIR/config/"
                    cp config/test.properties "$DEPLOY_DIR/config/"

                    echo "DEPLOYMENT_COMPLETED"
                '''
            }
        }

        stage('Run and Verify') {
            steps {
                script {
                    try {
                        withCredentials([
                            string(
                                credentialsId: 'library-extension-key',
                                variable: 'LIBRARY_EXTENSION_KEY'
                            )
                        ]) {
                            withEnv([
                                "APP_CONFIG=config/${params.ENVIRONMENT}.properties"
                            ]) {
                                sh '''
                                    cd "$DEPLOY_DIR"

                                    grep -q "^app.environment=$ENVIRONMENT$" \
                                        "$APP_CONFIG"

                                    set -o pipefail

                                    printf '0\\n' | java \
                                        -Dapp.config="$APP_CONFIG" \
                                        -jar library-1.0-SNAPSHOT.jar

                                    echo "SMOKE_TEST_PASSED"
                                '''
                            }
                        }

                    } catch (Exception e) {
                        echo "RUN_OR_VERIFY_FAILED: ${e.getMessage()}"

                        sh '''
                            if [ -f "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar.backup" ]; then
                                cp "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar.backup" \
                                   "$DEPLOY_DIR/library-1.0-SNAPSHOT.jar"
                                echo "ROLLBACK_COMPLETED"
                            else
                                echo "NO_BACKUP_AVAILABLE"
                            fi
                        '''

                        throw e
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'PIPELINE_SUCCESS'
        }

        failure {
            echo 'PIPELINE_FAILED'
        }

        always {
            echo 'PIPELINE_FINISHED'
        }
    }
}
