
pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Выберите окружение приложения'
        )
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

        stage('Run Application') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'library-extension-key',
                        variable: 'LIBRARY_EXTENSION_KEY'
                    )
                ]) {
                    sh '''
                        echo "Selected environment: ${APP_ENV}"
                        printf "0\\n" | java \
                            -Dapp.config=config/${APP_ENV}.properties \
                            -jar target/library-1.0-SNAPSHOT.jar
                    '''
                }
            }
        }
    }
}
