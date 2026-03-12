package com.bodegaflorian.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SupabaseConexionTest {

    @Test
    fun testSupabaseConexion() = runBlocking {
        val cliente = createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY
        ) {
            install(Postgrest)
        }
        val response = cliente.postgrest["usuarios"].select()
        assertTrue(response.data.isNotEmpty())
    }
}