package com.example

import com.example.ui.ChefAiViewModel
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun chefAiViewModel_hasNoArgConstructor() {
    val vm = ChefAiViewModel::class.java.getDeclaredConstructor().newInstance()
    assertNotNull(vm.chatState.value)
  }
}
