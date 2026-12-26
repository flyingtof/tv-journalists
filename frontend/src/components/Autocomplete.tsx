import React, { useEffect, useState } from 'react';
import { useI18n } from '../i18n/useI18n';
import '../styles/Autocomplete.css';

interface AutocompleteProps {
  suggestions: string[];
  value?: string;
  onChange?: (e: React.ChangeEvent<HTMLInputElement>) => void;
  onSelect: (value: string) => void;
  onKeyDown?: (e: React.KeyboardEvent<HTMLInputElement>) => void;
  name: string;
  id: string;
  placeholder: string;
}

export const Autocomplete: React.FC<AutocompleteProps> = ({ suggestions, value, onChange, onSelect, onKeyDown, name, id, placeholder }) => {
  const { t } = useI18n();
  const [showSuggestions, setShowSuggestions] = useState(false);
  const [activeIndex, setActiveIndex] = useState(-1);
  const [internalValue, setInternalValue] = useState('');
  const isControlled = value !== undefined;
  const inputValue = isControlled ? value : internalValue;
  const filteredSuggestions = suggestions.filter((suggestion) =>
    suggestion.toLowerCase().includes(inputValue.toLowerCase()),
  );
  const isListOpen = showSuggestions && inputValue !== '' && filteredSuggestions.length > 0;
  const listboxId = `${id}-listbox`;
  const getOptionId = (index: number) => `${id}-option-${index}`;
  const activeOptionId =
    isListOpen && activeIndex >= 0 && activeIndex < filteredSuggestions.length ? getOptionId(activeIndex) : undefined;

  useEffect(() => {
    if (activeOptionId) {
      document.getElementById(activeOptionId)?.scrollIntoView?.({ block: 'nearest' });
    }
  }, [activeOptionId]);

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const userInput = e.currentTarget.value;
    if (!isControlled) {
      setInternalValue(userInput);
    }
    setShowSuggestions(true);
    setActiveIndex(-1);
    if (onChange) onChange(e);
  };

  const handleClick = (suggestion: string) => {
    onSelect(suggestion);
    setShowSuggestions(false);
    setActiveIndex(-1);
    if (!isControlled) {
      setInternalValue('');
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    onKeyDown?.(e);
    // Enter and the arrows belong to the input method while it is composing a character
    if (e.defaultPrevented || e.nativeEvent.isComposing) return;

    const count = filteredSuggestions.length;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      if (inputValue === '' || count === 0) return;
      e.preventDefault();
      setShowSuggestions(true);
      if (e.key === 'ArrowDown') {
        setActiveIndex(isListOpen ? (activeIndex + 1) % count : 0);
      } else {
        setActiveIndex(isListOpen && activeIndex > 0 ? activeIndex - 1 : count - 1);
      }
    } else if (e.key === 'Enter' && isListOpen) {
      e.preventDefault();
      if (activeOptionId) handleClick(filteredSuggestions[activeIndex]);
    } else if (e.key === 'Escape' && isListOpen) {
      e.preventDefault();
      setShowSuggestions(false);
      setActiveIndex(-1);
    }
  };

  const suggestionsListComponent = () => {
    if (showSuggestions && inputValue) {
      if (filteredSuggestions.length) {
        return (
          <ul
            id={listboxId}
            role="listbox"
            aria-label={t('autocomplete.suggestions')}
            className="autocomplete-suggestions"
          >
            {filteredSuggestions.map((suggestion, index) => {
              return (
                <li
                  key={suggestion}
                  id={getOptionId(index)}
                  role="option"
                  aria-selected={index === activeIndex}
                  onMouseDown={() => handleClick(suggestion)}
                  className={`autocomplete-suggestion${index === activeIndex ? ' autocomplete-suggestion-active' : ''}`}
                >
                  {suggestion}
                </li>
              );
            })}
          </ul>
        );
      } else {
        return (
          <div className="autocomplete-no-suggestions">
            <em>No suggestions available.</em>
          </div>
        );
      }
    }
    return null;
  };

  return (
    <div className="autocomplete-container">
      <input
        type="text"
        onChange={handleChange}
        value={inputValue}
        onKeyDown={handleKeyDown}
        role="combobox"
        aria-autocomplete="list"
        aria-expanded={isListOpen}
        aria-controls={isListOpen ? listboxId : undefined}
        aria-activedescendant={activeOptionId}
        autoComplete="off"
        name={name}
        id={id}
        placeholder={placeholder}
        className="autocomplete-input"
        onBlur={() => setTimeout(() => setShowSuggestions(false), 100)}
      />
      {suggestionsListComponent()}
    </div>
  );
};
