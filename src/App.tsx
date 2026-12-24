import { useCallback, useState } from 'react';
import { AppProvider, useApp } from './context/AppContext';
import { GenderAvatar, getEffectiveGender, SplashScreen } from './components/Common';
import { BOTTOM_NAV_ICON_MAP, PRESERVED_BRAND_ASSETS } from './assets/premiumAssets';
import { PremiumIsometricIcon } from './components/PremiumIcons';
import { HomeMapScreen } from './screens/HomeMapScreen';
import { LocationSearchScreen } from './screens/LocationSearchScreen';
import {
  LiveNavigationScreen,
  RouteAlternativesScreen,
  RouteDetailsScreen,
  RoutePreviewScreen,
} from './screens/RouteScreens';
import {
  CategoryResultsScreen,
  DestinationDetailsScreen,
  ExploreHomeScreen,
  NearbyPlacesScreen,
} from './screens/ExploreScreens';
import { ReportHazardScreen } from './screens/ReportHazardScreen';
import {
  EmergencyAssistanceScreen,
  HelpAboutScreen,
  NearbyEmergencyFacilitiesScreen,
  OfflineDataScreen,
  ProfileScreen,
  RecentSearchesScreen,
  SavedPlacesScreen,
  SettingsScreen,
  TravelPreferencesScreens,
} from './screens/ProfileAndEmergencyScreens';
import { BottomNavTab } from './types/models';

function ContextRouteShell() {
  const {
    activeTab,
    setActiveTab,
    currentHome,
    currentExplore,
    pushHome,
    openProfile,
    profile,
    toastMessage,
  } = useApp();

  const [showSplash, setShowSplash] = useState(true);
  const handleSplashDone = useCallback(() => setShowSplash(false), []);

  const showMobileBottomBar =
    (activeTab === 'HOME' && currentHome.screen === 'home_map') ||
    (activeTab === 'EXPLORE' && currentExplore.screen === 'explore_home') ||
    activeTab === 'REPORT';

  const isLiveNav = activeTab === 'HOME' && currentHome.screen === 'live_navigation';

  const renderHome = () => {
    switch (currentHome.screen) {
      case 'home_map':
        return <HomeMapScreen />;
      case 'location_search':
        return <LocationSearchScreen />;
      case 'route_alternatives':
        return <RouteAlternativesScreen />;
      case 'route_details':
        return <RouteDetailsScreen />;
      case 'route_preview':
        return <RoutePreviewScreen />;
      case 'live_navigation':
        return <LiveNavigationScreen />;
      case 'emergency_assistance':
        return <EmergencyAssistanceScreen />;
      case 'nearby_emergency':
        return <NearbyEmergencyFacilitiesScreen />;
      case 'profile':
        return <ProfileScreen />;
      case 'saved_places':
        return <SavedPlacesScreen />;
      case 'recent_searches':
        return <RecentSearchesScreen />;
      case 'travel_context':
        return <TravelPreferencesScreens mode="context" />;
      case 'vehicle_prefs':
        return <TravelPreferencesScreens mode="vehicle" />;
      case 'travel_prefs':
        return <TravelPreferencesScreens mode="route" />;
      case 'settings':
        return <SettingsScreen />;
      case 'offline_data':
        return <OfflineDataScreen />;
      case 'help_about':
        return <HelpAboutScreen />;
      default:
        return <HomeMapScreen />;
    }
  };

  const renderExplore = () => {
    switch (currentExplore.screen) {
      case 'explore_home':
        return <ExploreHomeScreen />;
      case 'category_results':
        return <CategoryResultsScreen categoryId={currentExplore.categoryId} />;
      case 'destination_details':
        return <DestinationDetailsScreen destinationId={currentExplore.destinationId} />;
      case 'nearby_places':
        return <NearbyPlacesScreen />;
    }
  };

  const tabs: { id: BottomNavTab; label: string }[] = [
    { id: 'HOME', label: 'Home' },
    { id: 'EXPLORE', label: 'Explore' },
    { id: 'REPORT', label: 'Report' },
  ];

  return (
    <div className="h-full w-full flex flex-col lg:flex-row bg-[#f8fafd] dark:bg-[#0b121c] text-[#1c2431] dark:text-[#edf1f7] overflow-hidden">
      {/* Desktop Left Navigation Rail (Google Maps / Apple Maps web pattern) */}
      {!isLiveNav && (
        <aside
          aria-label="Primary navigation"
          className="hidden lg:flex w-[80px] shrink-0 flex-col items-center justify-between py-4 bg-white dark:bg-[#111b29] border-r border-[#e3e8f0] dark:border-[#1f2e42] z-30"
        >
          <div className="flex flex-col items-center gap-5 w-full">
            <button
              type="button"
              onClick={() => setActiveTab('HOME')}
              aria-label="ContextRoute AI Home"
              className="w-11 h-11 rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center justify-center cr-press cursor-pointer"
            >
              <img
                src={PRESERVED_BRAND_ASSETS.splashLogo}
                alt="ContextRoute AI"
                className="w-8 h-8 object-contain"
              />
            </button>

            <nav className="flex flex-col items-center gap-2 w-full px-2">
              {tabs.map(({ id, label }) => {
                const active = activeTab === id;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setActiveTab(id)}
                    aria-current={active ? 'page' : undefined}
                    className={`w-full py-2 rounded-2xl flex flex-col items-center gap-1 cr-press cursor-pointer ${
                      active
                        ? 'bg-[#e8f0fe] dark:bg-[#1a73e8]/22 text-[#1a73e8] dark:text-[#8ab4f8]'
                        : 'text-[#566070] dark:text-[#aeb8c7] hover:bg-[#f4f7fc] dark:hover:bg-[#162233]'
                    }`}
                  >
                    <PremiumIsometricIcon
                      icon={BOTTOM_NAV_ICON_MAP[id]}
                      size={28}
                      active={active}
                    />
                    <span className="text-[11px] font-semibold tracking-[-0.01em] whitespace-nowrap">
                      {label}
                    </span>
                  </button>
                );
              })}
            </nav>
          </div>

          <div className="flex flex-col items-center gap-3 w-full px-2">
            <button
              type="button"
              onClick={() => {
                setActiveTab('HOME');
                pushHome({ screen: 'emergency_assistance' });
              }}
              aria-label="Emergency Assistance (112)"
              title="Emergency Assistance (112)"
              className="w-full py-2 rounded-2xl flex flex-col items-center gap-1 text-[#d32f2f] dark:text-[#f87171] hover:bg-[#fef2f2] dark:hover:bg-[#d32f2f]/15 cr-press cursor-pointer"
            >
              <PremiumIsometricIcon icon="prof_emergency" size={26} />
              <span className="text-[10px] font-semibold whitespace-nowrap">SOS 112</span>
            </button>

            <button
              type="button"
              onClick={openProfile}
              aria-label="Open Profile"
              title="Profile & Settings"
              className="w-11 h-11 rounded-full border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center justify-center cr-press cr-shadow-sm cursor-pointer bg-white dark:bg-[#162233]"
            >
              <GenderAvatar
                gender={getEffectiveGender(profile.displayName, profile.avatarColorIndex)}
                className="w-9 h-9 rounded-full"
              />
            </button>

            <span className="text-[9px] font-medium text-[#737e8f] text-center leading-tight">
              Team ATS
            </span>
          </div>
        </aside>
      )}

      {/* Main Content Stage */}
      <main className="flex-1 min-h-0 min-w-0 relative flex flex-col">
        <div className="flex-1 min-h-0 relative">
          {activeTab === 'HOME' && renderHome()}
          {activeTab === 'EXPLORE' && renderExplore()}
          {activeTab === 'REPORT' && <ReportHazardScreen />}
        </div>

        {toastMessage && (
          <div
            role="status"
            className="pointer-events-none fixed bottom-24 lg:bottom-6 left-1/2 -translate-x-1/2 z-40 rounded-xl bg-[#0f1e36] dark:bg-[#f3f6fb] text-white dark:text-[#0b121c] px-4 py-2.5 text-xs font-semibold cr-shadow-float whitespace-nowrap animate-cr-screen-in"
          >
            {toastMessage}
          </div>
        )}
      </main>

      {/* Mobile Bottom Navigation Bar */}
      {!isLiveNav && (
        <footer className="lg:hidden shrink-0 bg-white/95 dark:bg-[#111b29]/95 backdrop-blur-md z-30">
          {showMobileBottomBar && (
            <nav
              aria-label="Mobile navigation"
              className="border-t border-[#e3e8f0] dark:border-[#1f2e42] h-[64px] flex items-center justify-around px-2"
            >
              {tabs.map(({ id, label }) => {
                const active = activeTab === id;
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => setActiveTab(id)}
                    aria-current={active ? 'page' : undefined}
                    className="flex flex-col items-center justify-center gap-0.5 flex-1 min-h-[48px] cursor-pointer cr-press"
                  >
                    <span
                      className={`px-4 py-0.5 rounded-2xl transition-colors flex items-center justify-center ${
                        active ? 'bg-[#e8f0fe] dark:bg-[#1a73e8]/22' : ''
                      }`}
                    >
                      <PremiumIsometricIcon
                        icon={BOTTOM_NAV_ICON_MAP[id]}
                        size={26}
                        active={active}
                      />
                    </span>
                    <span
                      className={`text-[11px] font-semibold ${
                        active
                          ? 'text-[#1a73e8] dark:text-[#8ab4f8]'
                          : 'text-[#566070] dark:text-[#aeb8c7]'
                      }`}
                    >
                      {label}
                    </span>
                  </button>
                );
              })}
            </nav>
          )}
          <div className="border-t border-[#e3e8f0]/70 dark:border-[#1f2e42] py-1 text-center text-[10px] font-medium text-[#737e8f]">
            Made by Team ATS
          </div>
        </footer>
      )}

      {showSplash && <SplashScreen onFinished={handleSplashDone} />}
    </div>
  );
}

export function App() {
  return (
    <AppProvider>
      <ContextRouteShell />
    </AppProvider>
  );
}
