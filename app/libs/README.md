# Discord Social SDK

The Android build uses Discord Social SDK 1.11.25943. Download the official
Discord Social SDK for C++ from the Discord Developer Portal and extract
`discord_social_sdk/lib/release/discord_partner_sdk.aar` into this directory.
The SDK and its redistribution are subject to Discord's terms.

Rich Presence uses the Discord Android app's signed-in account. This may differ
from the account displayed in Nullstrap's OAuth or WebView account settings.
Discord must be installed and signed in; the direct RPC integration does not
open a second authorization flow.
