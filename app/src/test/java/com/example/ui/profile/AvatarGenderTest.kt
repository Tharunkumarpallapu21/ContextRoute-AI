package com.example.ui.profile

import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarGenderTest {

    @Test
    fun `defaultAvatarGenderForName infers MALE for common Indian male names`() {
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Tharun"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Arjun"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Rahul Kumar"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Karthik S"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Sai Ram"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Vikram Singh"))
    }

    @Test
    fun `defaultAvatarGenderForName infers MALE for male prefixes`() {
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Mr. Sharma"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Sri Krishna"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Shri Naresh"))
        assertEquals(AvatarGender.MALE, defaultAvatarGenderForName("Master Aditya"))
    }

    @Test
    fun `defaultAvatarGenderForName infers FEMALE for female names and female prefixes`() {
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("Ms. Ananya"))
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("Mrs. Priya"))
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("Smt. Lakshmi"))
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("Miss Kavya"))
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("Pooja"))
    }

    @Test
    fun `defaultAvatarGenderForName falls back to FEMALE for blank names`() {
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName(""))
        assertEquals(AvatarGender.FEMALE, defaultAvatarGenderForName("   "))
    }

    @Test
    fun `UserProfile effectiveGender respects manual avatarColorIndex override`() {
        val autoProfile = UserProfile(displayName = "Tharun", avatarColorIndex = 0)
        assertEquals(AvatarGender.MALE, autoProfile.effectiveGender())

        val overrideFemaleProfile = UserProfile(displayName = "Tharun", avatarColorIndex = 2)
        assertEquals(AvatarGender.FEMALE, overrideFemaleProfile.effectiveGender())

        val overrideMaleProfile = UserProfile(displayName = "Ananya", avatarColorIndex = 1)
        assertEquals(AvatarGender.MALE, overrideMaleProfile.effectiveGender())
    }
}
