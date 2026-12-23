export interface Pagination {
  current_page: number;
  next_page: string | null;
  prev_page: string | null;
  total_pages?: number | null;
}

export interface AnimeListItem {
  title: string;
  episode: string;
  status: string;
  type: string;
  url: string;
  slug: string;
  image: string | null;
}

export interface HomeItem {
  title_short: string;
  title_full: string;
  episode: string;
  type: string;
  status: string;
  url: string;
  slug: string;
  image: string | null;
}

export interface HomeData {
  source: string;
  count: number;
  latest_release: HomeItem[];
  recommendation: HomeItem[];
}

export interface AnimeListData {
  source: string;
  count: number;
  page: number;
  pagination: Pagination;
  results: AnimeListItem[];
}

export interface GenreRef {
  name: string;
  slug: string;
  link: string;
}

export interface CharacterPair {
  character: {
    name: string;
    role: string;
    image: string | null;
  };
  voice_actor: {
    name: string;
    role: string;
    image: string | null;
    link?: string | null;
    slug?: string | null;
  };
}

export interface AnimeDetailInfo {
  title: string;
  alter_title?: string;
  thumbnail: string | null;
  rating?: string;
  trailer?: string | null;
  status?: string;
  type?: string;
  duration?: string;
  released?: string;
  season?: GenreRef[];
  studio?: GenreRef[];
  director?: GenreRef[];
  producers?: GenreRef[];
  genres: GenreRef[];
  synopsis?: string;
  description?: string;
  characters_voice_actors?: CharacterPair[];
  tags?: GenreRef[];
  [key: string]: unknown;
}

export interface AnimeEpisode {
  episode: string;
  title: string;
  sub: string;
  date: string;
  url: string;
  slug: string;
}

export interface AnimeDetailData {
  source: string;
  slug: string;
  detail: AnimeDetailInfo;
  episodes: AnimeEpisode[];
  recommended_series: AnimeListItem[];
}

export interface WatchDetail {
  thumbnail?: string | null;
  series_title?: string;
  alter_title?: string;
  rating?: string;
  genres?: GenreRef[];
  description?: string;
  [key: string]: unknown;
}

export interface WatchEpisode {
  id?: string;
  title: string;
  episode_info: string;
  url: string;
  slug: string;
  image?: string | null;
  selected?: boolean;
}

export interface WatchData {
  source: string;
  slug: string;
  title: string;
  iframe: string | null;
  detail: WatchDetail;
  episodes: WatchEpisode[];
  recommended: HomeItem[];
}

export interface GenreData {
  source: string;
  genre: string;
  slug: string;
  page: number;
  pagination: Pagination;
  results: AnimeListItem[];
}

export interface SearchData {
  source: string;
  query: string;
  search_title?: string;
  page: number;
  pagination: Pagination;
  results: AnimeListItem[];
}
