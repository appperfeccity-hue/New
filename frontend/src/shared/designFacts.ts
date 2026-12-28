/** Labels of the approved design facts. The server owns the list of permitted values. */
export const WALL_PURPOSES: Record<string, string> = {
  TV_UNIT: 'TV unit wall', LIVING_ROOM: 'Living room wall', BED_BACK: 'Bed back wall', HOME_ENTRANCE: 'Home entrance wall',
  MANDIR_CORNER: 'Mandir corner wall', STUDY: 'Study wall', PHOTO: 'Photo wall', BATHROOM: 'Bathroom wall',
  DINING: 'Dining wall', VANITY_CORNER: 'Vanity corner wall', KIDS_ROOM: 'Kids room wall',
  CUSTOM: 'Custom wall (only if no other fits)',
};

export const ROOMS: Record<string, string> = {
  LIVING_ROOM: 'Living Room', BEDROOM: 'Bedroom', DINING_ROOM: 'Dining Room', OFFICE: 'Office', BATHROOM: 'Bathroom',
  HOME_ENTRANCE: 'Home Entrance', KIDS_ROOM: 'Kids Room',
};

export const LIGHTING_TYPES: Record<string, string> = { NONE: 'No lighting', PROFILE: 'Profile Light', COVE: 'Cove Light' };

export const WALL_TYPES: Record<string, string> = { STRAIGHT: 'Straight', L_CORNER: 'L-Corner' };
