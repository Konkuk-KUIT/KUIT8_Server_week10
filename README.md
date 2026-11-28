# JPA 주문 조회 성능 비교 미션

같은 주문 데이터를 여러 조회 방식으로 가져오면서 **실행 SQL, 준비된 SQL 문 수, 응답 결과, 실행 시간**을 비교합니다. 코드를 구현하는 것뿐 아니라 관찰한 차이가 왜 발생하는지 설명하는 것이 목표입니다.

## 학습 목표

- 지연 로딩과 영속성 컨텍스트가 조회에 미치는 영향을 이해합니다.
- N+1 현상을 관찰하고 Fetch Join으로 개선합니다.
- 페이징과 DTO Projection을 구현하고 동일한 조건에서 결과를 비교합니다.
- 측정 조건을 명시하고 결과를 근거로 분석합니다.

## 미션 한눈에 보기

1. 프로젝트를 실행하고 제공된 기본 주문 조회와 데이터를 확인합니다.
2. 기본 조회 테스트로 반환 건수와 SQL 문 수를 확인합니다.
3. Fetch Join 전체 조회를 구현해 기본 조회와 비교합니다.
4. 회원을 함께 조회하는 페이지 엔티티 조회를 구현합니다.
5. 같은 페이지를 DTO Projection으로 직접 조회하도록 구현합니다.
6. 제공된 비교 테스트를 실행하고 SQL을 살펴봅니다.
7. 측정 결과와 분석을 PR 본문에 자유롭게 작성합니다.

### 공통 데이터와 조회 조건

프로그램이 시작되면 `TestDataLoader`가 회원 **1,000명**, 회원마다 주문 **10개**, 총 **주문 10,000개**를 생성합니다. 주문은 한 회원에 속하며, 여러 주문이 같은 회원을 참조합니다.

| 항목 | 조건 |
| --- | --- |
| 데이터베이스 | H2 인메모리 DB |
| 주문과 회원 관계 | 주문 → 회원 다대일(`@ManyToOne`), 지연 로딩 |
| 응답 DTO | 제공된 `OrderResponse` |
| 응답 필드 | 주문 ID(`orderId`), 회원 이름(`memberName`), 상품명(`itemName`), 가격(`price`) |
| 전체 조회 정렬 | 주문 ID 오름차순 |
| 페이지 조회 | 페이지당 20건, 주문 ID 오름차순 |
| 비교 테스트 페이지 | 0페이지. 다음 페이지 중복 여부도 확인 |

부원들이 조회할 필드나 페이지 크기를 새로 정하는 과제는 아닙니다. **위 조건을 만족하도록 조회 방식을 구현**하고 비교합니다. `OrderResponse`는 이미 제공됩니다.

### 비교할 네 가지 방식

| 방식 | 처리 건수 | 조회 흐름 |
| --- | --- | --- |
| 기본 조회 | 전체 주문 | 주문 엔티티를 조회하고, DTO 변환 중 회원 이름에 접근 |
| Fetch Join | 전체 주문 | 주문과 회원을 함께 엔티티로 조회하고 DTO로 변환 |
| 페이지 엔티티 → DTO | 한 페이지 20건 | 주문과 회원을 함께 엔티티로 조회하고 DTO로 변환 |
| 페이지 DTO Projection | 한 페이지 20건 | 응답에 필요한 값들을 직접 조회해 DTO 생성 |

**기본 조회와 Fetch Join**, **페이지 엔티티 조회와 DTO Projection**을 각각 비교합니다. 전체 조회와 페이지 조회는 처리 건수가 다르므로 실행 시간만으로 어느 방식이 더 낫다고 판단하지 않습니다.

## 0. 프로젝트 실행하기

### 준비물

- JDK 17
- IntelliJ IDEA 등 Java IDE
- 의존성 다운로드를 위한 인터넷 연결

Gradle Wrapper와 H2가 프로젝트에 포함되어 있어 Gradle이나 데이터베이스를 별도로 설치할 필요가 없습니다. IntelliJ에서 프로젝트 폴더를 열고 Gradle 동기화가 끝날 때까지 기다리세요. 프로젝트의 Gradle JVM도 JDK 17로 설정합니다.

### 실행

IntelliJ에서 애플리케이션의 실행 버튼을 누르거나, `build.gradle`이 있는 프로젝트 루트 터미널에서 다음 명령을 실행하세요.

Windows PowerShell:

```powershell
.\gradlew.bat bootRun
```

macOS/Linux:

```bash
./gradlew bootRun
```

처음 실행할 때는 의존성 다운로드와 데이터 생성에 시간이 걸릴 수 있습니다. 시작한 뒤 다음 주소를 열어 주문 JSON이 나오는지 확인하세요.

```text
http://localhost:8080/orders
```

주문 10,000건이 반환됩니다. 앱을 종료하면 H2 메모리 데이터는 사라지고, 다시 실행하면 새로 생성됩니다. 테스트는 애플리케이션과 별도의 테스트 실행 환경에서 데이터를 생성합니다.

앱이 실행 중일 때 H2 콘솔은 `http://localhost:8080/h2-console`에서 사용할 수 있습니다. JDBC URL은 `jdbc:h2:mem:mission`, 사용자 이름은 `sa`, 비밀번호는 빈칸입니다.

### 먼저 살펴볼 파일

| 파일 | 역할 |
| --- | --- |
| `domain/Member.java` | 회원 엔티티 |
| `domain/PurchaseOrder.java` | 주문 엔티티와 회원 지연 로딩 설정 |
| `config/TestDataLoader.java` | 회원과 주문 데이터 생성 |
| `dto/OrderResponse.java` | 네 가지 방식에서 사용할 응답 DTO |
| `repository/OrderRepository.java` | 조회 쿼리를 작성할 곳 |
| `service/OrderQueryService.java` | 페이지 조건과 엔티티 → DTO 변환을 구현할 곳 |
| `web/OrderController.java` | API 요청과 서비스 호출을 연결할 곳 |
| `test/.../OrderQueryMeasurementTest.java` | 기본 조회를 측정하는 예시 테스트 |
| `test/.../OrderQueryComparisonTest.java` | 네 가지 방식의 결과와 측정값을 비교하는 제공 테스트 |

### 제공된 메서드와 API

| 미션 | Repository | Service | API |
| --- | --- | --- | --- |
| 기본 조회 | 기본 `findAll()` 사용 | `findBasic()` | `GET /orders` |
| Fetch Join | `findAllWithMember()` | `findWithFetchJoin()` | `GET /orders/fetch-join` |
| 페이지 엔티티 | `findPageWithMember(Pageable)` | `findPage(int)` | `GET /orders/page?page=0` |
| DTO Projection | `findPageAsDto(Pageable)` | `findPageAsDto(int)` | `GET /orders/projection?page=0` |

기본 조회는 구현되어 있습니다. 나머지 미완성 메서드는 `UnsupportedOperationException`을 던지므로 구현 전에 호출하면 오류가 발생합니다. Repository의 미완성 메서드는 `default`와 메서드 본문을 제거하고 선언과 필요한 쿼리를 작성하세요. Service와 Controller의 예외 부분은 실제 구현으로 바꾸세요.

## 1. 기본 조회 관찰

### 무엇을 확인하나요?

`PurchaseOrder`에서 회원은 다음과 같이 지연 로딩으로 설정되어 있습니다.

```java
@ManyToOne(fetch = FetchType.LAZY, optional = false)
private Member member;
```

주문을 가져올 때 회원의 모든 정보를 바로 가져오지 않고, 실제 회원 정보가 필요할 때 추가 조회가 발생할 수 있습니다. `OrderQueryService.findBasic()`에서는 주문을 `OrderResponse`로 변환할 때 `order.getMember().getName()`에 접근합니다.

### 기본 조회 테스트 실행

IntelliJ에서 `OrderQueryMeasurementTest`를 열고 클래스 또는 테스트 메서드 옆의 초록색 실행 버튼을 누르세요. 테스트를 찾기 어렵다면 Shift를 두 번 눌러 클래스 이름으로 검색할 수 있습니다.

터미널에서 실행하려면:

```powershell
.\gradlew.bat test --tests "*OrderQueryMeasurementTest" --rerun-tasks
```

macOS/Linux는 `./gradlew`를 사용합니다. 실행 후 반환 건수와 `준비된 SQL 문 수`를 확인하세요. 출력이 길면 IntelliJ 실행 창에서 `기본 조회:`를 검색하거나 `build/reports/tests/test/index.html`의 테스트 출력 결과를 확인하세요.

제공 데이터와 설정에서 기본 조회의 예상값은 주문 **10,000건**, 준비된 SQL **1,001개**입니다. 이 테스트는 제공된 데이터와 설정에 대한 예상값을 검증합니다. 실제 SQL 로그와 함께 확인하세요.

### 왜 주문 10,000건인데 SQL이 10,001개가 아닐까요?

기본 조회에서는 주문을 한 번 조회한 뒤 회원 이름을 읽는 과정에서 추가 조회가 발생합니다. 하지만 회원 한 명이 주문 10개를 갖고 있습니다. 이미 조회한 같은 회원 엔티티가 영속성 컨텍스트에 있다면 1차 캐시에서 재사용하므로, 이 데이터에서는 서로 다른 회원 1,000명에 대한 조회가 각각 발생합니다. 설정, 데이터, 영속성 컨텍스트 상태에 따라 쿼리 수는 달라질 수 있습니다.

SQL을 직접 보려면 `sql` 프로필을 켜고 별도로 실행하세요. 데이터 생성 INSERT가 많이 출력되므로 주문 및 회원 **SELECT** 부분을 찾아보세요.

```powershell
.\gradlew.bat test --tests "*OrderQueryMeasurementTest" --rerun-tasks "-Dspring.profiles.active=sql"
```

IntelliJ에서 테스트를 실행한다면 테스트 실행 설정의 **VM options**에 `-Dspring.profiles.active=sql`을 추가할 수 있습니다. 시간 측정 시에는 이 옵션을 제거하세요.

## 2. Fetch Join 전체 조회 구현

### 목표

주문을 가져올 때 연관된 회원을 함께 조회하고, 기본 조회와 SQL 및 결과가 어떻게 달라지는지 확인합니다.

### 구현할 내용

1. `OrderRepository.findAllWithMember()`에 주문과 회원을 함께 가져오는 JPQL Fetch Join을 작성합니다.
2. `OrderQueryService.findWithFetchJoin()`에서 결과를 `OrderResponse` 목록으로 변환합니다. 기본 조회의 변환 코드를 참고하세요.
3. `OrderController.findWithFetchJoin()`에서 서비스를 호출합니다.
4. 기본 조회와 Fetch Join 조회 모두 주문 ID 오름차순으로 정렬합니다. 기본 `findAll()`만으로는 순서가 보장되지 않습니다.
5. `/orders/fetch-join`에서 결과를 확인합니다.

두 방식 모두 주문 전체를 반환하며 `OrderResponse`의 네 필드와 순서가 같아야 합니다. 비교 테스트가 구현 완료 후 이를 검증합니다. 필요하다면 별도 테스트를 추가해도 됩니다.

힌트: `@Query`, JPQL의 `join fetch`, `Sort`를 살펴보세요. JPQL은 테이블이나 컬럼 이름이 아니라 엔티티와 필드 이름을 사용합니다. Fetch Join으로 회원 이름을 읽을 때 추가 조회가 어떻게 달라지는지 SQL로 확인하세요.

## 3. 페이지 엔티티 조회 구현

### 목표와 조회 흐름

주문 전체가 아니라 필요한 페이지만 조회합니다. 이 단계에서는 **주문과 회원을 함께 엔티티로 가져온 뒤 `OrderResponse`로 변환**합니다.

```text
주문 + 회원 엔티티 조회 → OrderResponse 변환 → 페이지 반환
```

### 구현할 내용

1. `OrderRepository.findPageWithMember(Pageable)`에 회원을 함께 조회하는 페이지 쿼리를 작성합니다. 전체 건수도 확인할 수 있도록 구성하세요.
2. `OrderQueryService.findPage(int page)`에서 페이지 크기 **20**, 주문 ID **오름차순** 조건으로 조회하고 `Page<OrderResponse>`로 변환합니다.
3. `OrderController.findPage()`에서 페이지 번호를 서비스에 전달합니다.
4. `/orders/page?page=0`과 `/orders/page?page=1`을 확인합니다. 페이지 번호는 0부터 시작합니다.
5. 응답의 `content`, `totalElements`, `totalPages`와 각 페이지의 주문 ID가 겹치지 않는지 확인합니다.

힌트: `Pageable`, `PageRequest`, `Sort`, `Page.map()`을 살펴보세요. `Page`를 반환할 때는 데이터 조회 외에 전체 건수 조회 SQL이 실행될 수 있지만, count 쿼리는 상황에 따라 생략되기도 합니다. 실제 SQL을 확인하세요.

## 4. 페이지 DTO Projection 구현

### 목표와 조회 흐름

이번에는 엔티티를 조회한 뒤 변환하지 않고, 쿼리에서 `OrderResponse`에 필요한 값을 선택해 DTO를 직접 생성합니다.

```text
주문 ID + 회원 이름 + 상품명 + 가격 조회 → OrderResponse 생성 → 페이지 반환
```

이 값들은 이미 제공된 `OrderResponse`의 `orderId`, `memberName`, `itemName`, `price`에 대응합니다. Step 3과 페이지 크기, 정렬, 응답 필드를 동일하게 맞춰야 비교할 수 있습니다.

### 구현할 내용

1. `OrderRepository.findPageAsDto(Pageable)`에 필요한 값으로 `OrderResponse`를 직접 생성하는 쿼리를 작성합니다.
2. `OrderQueryService.findPageAsDto(int page)`에서 Step 3과 같은 페이지 크기와 정렬을 적용합니다.
3. `OrderController.findPageAsDto()`에서 서비스를 호출합니다.
4. `/orders/projection?page=0`의 응답을 페이지 엔티티 조회와 비교합니다.
5. 두 방식의 SELECT 컬럼, SQL 문 수, 결과와 실행 시간을 확인합니다. 제공된 비교 테스트가 응답 내용·순서·전체 건수도 검증합니다.

힌트: JPQL 생성자 표현식 `select new ...`, DTO의 전체 패키지 경로와 생성자 인자 순서를 살펴보세요.

### 엔티티와 DTO는 무엇이 다른가요?

엔티티 조회는 엔티티를 구성하는 데 필요한 값을 조회해 영속성 컨텍스트에서 관리합니다. DTO Projection은 쿼리에서 지정한 값으로 DTO를 직접 만들며, DTO 자체는 관리 대상 엔티티가 아닙니다. 필요한 필드만 선택할 수 있지만 **DTO의 컬럼이 항상 훨씬 적거나 실행 시간이 항상 더 짧은 것은 아닙니다.** 실제 엔티티 필드와 쿼리 선택 값에 따라 달라집니다.

이번 예제의 `PurchaseOrder`와 `Member` 필드는 많지 않습니다. 엔티티 조회와 DTO 조회의 실제 SELECT를 확인하고 어떤 차이가 있는지 기록하세요. SQL 개수도 두 방식이 같을 수 있습니다.

## 5. 네 가지 조회 방식 비교하기

### 비교 테스트 실행

미션 2~4를 모두 구현한 뒤 IntelliJ에서 `OrderQueryComparisonTest`를 열고 클래스 옆의 실행 버튼을 누르세요. 터미널에서는 다음과 같이 실행합니다.

```powershell
.\gradlew.bat test --tests "*OrderQueryComparisonTest" --rerun-tasks
```

macOS/Linux에서는 `./gradlew`를 사용합니다. 실행 결과에는 각 방식의 **반환 건수, 준비된 SQL 문 수, 실행 시간 중앙값**이 출력됩니다. 동일 조건의 전체 응답, 페이지 응답, 전체 건수, 다음 페이지의 ID 중복 여부도 검증합니다.

미션 2~4를 구현하기 전에 비교 테스트나 전체 테스트를 실행하면 미완성 메서드에서 예외가 발생해 실패합니다. 구현 전에는 `OrderQueryMeasurementTest`로 기본 조회만 확인하세요. 테스트를 찾지 못한다면 IntelliJ 프로젝트 동기화 및 Gradle 새로고침을 확인하세요.

### SQL 문 수는 어떻게 재나요?

Hibernate `Statistics`의 `getPrepareStatementCount()`로 조회 중 **준비된 SQL 문 수**를 확인합니다. 실제로 어떤 SQL이 실행됐는지, 데이터 조회와 count 조회가 각각 포함됐는지는 SQL 로그와 함께 확인하세요.

각 방식의 측정 전에는 다음을 차례로 수행합니다.

1. `flush()` — 영속성 컨텍스트의 변경 사항을 DB에 반영합니다.
2. `clear()` — 기존에 관리 중인 엔티티를 비워 앞선 조회가 결과에 영향을 주는 것을 줄입니다.
3. `statistics.clear()` — 이전 Hibernate 통계를 초기화합니다.
4. 서비스를 호출하고 DTO 변환이 끝난 뒤 SQL 문 수를 읽습니다.

통계는 애플리케이션 전체에 대한 것이므로 다른 테스트나 요청이 동시에 실행되지 않게 하세요.

### 한 번의 실행 시간은 어떻게 재나요?

조회 전 시작 시각과 조회가 끝난 뒤의 종료 시각을 기록하고 **종료 − 시작**을 계산합니다. `System.nanoTime()`을 이용한 흐름은 다음과 같습니다.

```java
long start = System.nanoTime();
service.findBasic();
long elapsed = System.nanoTime() - start;
```

이 시간에는 서비스 호출, DB 조회와 DTO 변환이 포함됩니다. **DB에서 SQL만 처리한 시간은 아닙니다.** 비교 테스트는 영속성 컨텍스트 초기화가 끝난 뒤부터 서비스 호출이 끝날 때까지의 시간을 측정합니다.

### 왜 중앙값을 사용하나요?

한 번의 실행 시간은 JVM 준비 상태나 PC의 다른 작업 때문에 튈 수 있습니다. 그래서 각 조회를 **준비 실행 3회** 한 뒤, **10회** 반복 측정하고 측정값의 중앙값을 출력합니다. 각 측정 전 영속성 컨텍스트는 다시 비웁니다.

중앙값은 측정 시간을 작은 순서로 정렬했을 때 가운데에 있는 값입니다. 예를 들어 다섯 번 측정해 `8, 9, 10, 11, 40ms`가 나왔다면 가운데 값은 `10ms`입니다. 극단적으로 튄 한 번의 값이 평균보다 중앙값에 미치는 영향이 적습니다.

측정값이 10개처럼 짝수라면 가운데 두 값인 **5번째와 6번째의 평균**을 중앙값으로 사용합니다. 예를 들어 두 값이 각각 10ms, 11ms라면 중앙값은 10.5ms입니다.

### 측정 결과를 해석할 때

- SQL 로그 출력이 시간에 영향을 줄 수 있으므로 **SQL 확인과 시간 측정은 별도로** 실행하세요. 시간 측정 시 `sql` 프로필을 끕니다.
- 기본 조회와 Fetch Join은 둘 다 전체 주문을 반환하므로 같은 조건에서 비교합니다.
- 페이지 엔티티 조회와 DTO Projection은 둘 다 같은 0페이지, 20건과 네 응답 필드를 기준으로 비교합니다.
- 전체 조회와 페이지 조회는 반환 건수가 다릅니다. 시간 차이를 비교할 때 처리량 차이를 함께 설명하세요.
- H2와 JVM, PC 환경, 데이터 양에 따라 결과는 달라집니다. PostgreSQL이나 MySQL에서도 같은 시간이 나오거나 같은 순서로 빠르다고 일반화할 수 없습니다.
- 결과가 예상과 달라도 실제 값을 그대로 기록하고 가능한 원인을 분석하세요.

## 6. 확장 질문: 컬렉션 Fetch Join과 페이징

현재 과제의 주문 → 회원 관계는 다대일이며, 회원의 주문 컬렉션은 모델에 없습니다. 별도 자료나 예제를 활용해 **일대다 컬렉션 Fetch Join과 페이징을 함께 사용할 때** 어떤 문제가 생길 수 있는지와 대안을 조사하세요. 참고 자료의 출처를 남기고, 직접 실험했다면 조건과 관찰 결과도 적어 주세요.

## 7. 제출 방법

구현한 코드와 필요한 테스트를 커밋한 뒤 PR을 제출하세요. 제목은 `[JPA 조회 미션] 이름`으로 작성합니다.

별도 보고서 파일을 만들 필요는 없습니다. PR 본문에 아래 내용을 **자유 형식**으로 작성하세요.

- 네 가지 방식 각각의 반환 건수, SQL 문 수, 주요 SQL과 선택 컬럼, 실행 시간
- OS, Java 버전, 데이터 크기와 페이지 조건, 측정 범위, 준비·반복 횟수, 평균 또는 중앙값
- 기본 조회에서 추가 회원 조회가 발생한 이유와 주문 수와 추가 쿼리 수가 반드시 같지 않은 이유
- 기본 조회와 Fetch Join의 SQL과 쿼리 수 차이
- 페이지 엔티티 → DTO와 DTO Projection의 선택 컬럼, 객체 처리 방식, 측정 결과 및 장단점
- 컬렉션 Fetch Join과 페이징을 함께 사용할 때의 문제와 대안, 참고 자료 출처
- 실습하며 궁금했거나 리뷰받고 싶은 부분

### 제출 전 확인

- [ ] Fetch Join, 페이지 엔티티 조회, DTO Projection의 Repository·Service·Controller 구현
- [ ] 두 전체 조회의 응답 내용과 순서 확인
- [ ] 첫 페이지와 다음 페이지의 ID 중복 여부 확인
- [ ] 페이지 엔티티 조회와 DTO Projection의 응답 및 전체 건수 확인
- [ ] 제공된 비교 테스트 실행 및 실제 SQL 확인
- [ ] PR 본문에 측정 조건, 결과 및 분석 작성
- [ ] 확장 질문 답변 및 참고 자료 출처 작성
