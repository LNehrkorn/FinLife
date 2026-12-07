package finlife.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class FinLifeApplication

fun main(args: Array<String>) {
    runApplication<FinLifeApplication>(*args)
}
