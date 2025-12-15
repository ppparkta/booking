# 공연 좌석 예약 시스템

## 애플리케이션 설계 구조

1. 추후 작성

## 실행 방법

### 테스트 실행 방법

1. 아래의 명령어를 통해 애플리케이션 테스트를 실행합니다.

    ```shell
    ./gradlew test
    ```

### 테스트 커버리지 확인 방법

1. JaCoCo를 사용하여 테스트 커버리지 리포트를 생성합니다.
    - *테스트 실행 시에도 커버리지 리포트는 자동으로 생성됩니다.

    ```shell
    ./gradlew jacocoTestReport
    ```

2. 다음 경로의 HTML 파일을 브라우저로 열어 커버리지를 확인할 수 있습니다.
    
    ```text
    build/reports/jacoco/test/html/index.html
    ```

### 서버 애플리케이션 실행 방법

1. 아래의 명령어를 통해 애플리케이션과 MySQL을 실행합니다.
   - 애플리케이션: http://localhost:8080
   - MySQL: localhost:3306

    ```shell
    docker-compose up --build
    ```

2. 아래의 명령어를 통해 애플리케이션과 데이터베이스를 종료합니다.
   - Docker volume을 포함하여 컨테이너를 정리합니다.

    ```shell
    docker-compose down -v 
    ```

## 요구사항 명세

## 기타

