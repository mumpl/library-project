
pipeline {
    agent any

    parameters {
        choice(
            name: 'ENVIRONMENT',
            choices: ['dev', 'test'],
            description: 'Выберите окружение'
        )
    }

    environment {
        DEPLOY_DIR = '/var/jenkins_home/deploy/library'
    }

    stages {

        stage('Build') {
            steps {
                sh 'mvn compile'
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

        stage('Dependencies') {
            steps {
                sh 'mvn dependency:tree'
            }
        }

        stage('Deploy') {
            steps {
                script {
                    def jar = 'target/library-1.0-SNAPSHOT.jar'
                    def dir = env.DEPLOY_DIR

                    if (!fileExists(jar)) {
                        error('JAR-файл не найден')
                    }

                    if (!fileExists('config/dev.properties') ||
                        !fileExists('config/test.properties')) {
                        error('Не найдены конфигурационные файлы')
                    }

                    sh """
                        mkdir -p '${dir}/config'
                        mkdir -p '${dir}/backup'

                        if [ -f '${dir}/application.jar' ]; then
                            cp '${dir}/application.jar' \
                               '${dir}/backup/previous-application.jar'
                        fi

                        cp '${jar}' '${dir}/application.jar'
                        cp config/dev.properties '${dir}/config/'
                        cp config/test.properties '${dir}/config/'

                        test -s '${dir}/application.jar'
                    """

                    echo 'Deploy завершён успешно'
                }
            }
        }

        stage('Run and Verify') {
            steps {
                script {
                    def dir = env.DEPLOY_DIR
                    def config = "${dir}/config/${params.ENVIRONMENT}.properties"

                    try {
                        def output = sh(
                            script: """
                                java -Dapp.config='${config}' \
                                     -jar '${dir}/application.jar'
                            """,
                            returnStdout: true
                        ).trim()

                        echo output

                        if (!output.contains('SMOKE_TEST_OK')) {
                            error('Smoke Testing не пройден')
                        }

                        echo 'Проверка приложения успешна'

                    } catch (Exception e) {
                        sh """
                            if [ -f '${dir}/backup/previous-application.jar' ]; then
                                cp '${dir}/backup/previous-application.jar' \
                                   '${dir}/application.jar'
                            else
                                rm -f '${dir}/application.jar'
                            fi
                        """

                        throw e
                    }
                }
            }
        }
    }
}
